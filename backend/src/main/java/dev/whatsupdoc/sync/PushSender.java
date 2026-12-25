package dev.whatsupdoc.sync;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.CheckResult;
import dev.whatsupdoc.results.CheckState;
import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.PlannedWork;
import dev.whatsupdoc.results.ResultQueries;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.settings.PushSettings;
import java.net.URI;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Sends the own checks to the other instance. Results stay marked as waiting until it answers with success,
 * so an interrupted connection loses nothing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PushSender {

    /** One run does not go on for ever while results keep coming. */
    private static final int MAX_BATCHES = 20;

    private final CheckCatalog catalog;

    private final ResultQueries results;

    private final PlannedWork work;

    private final RestClient pushClient;

    private final Clock clock;

    /** Sends batch after batch while a full one was delivered, so a backlog is worked off. */
    void push(PushSettings settings) {
        URI target = UriComponentsBuilder.fromUri(settings.url())
                .path("/api/ingest")
                .build()
                .toUri();
        List<Batch.Check> own = checks();
        int batches = 0;
        boolean more = true;
        while (more && batches < MAX_BATCHES) {
            more = deliver(target, settings.token(), own);
            batches++;
        }
    }

    /** Tells whether a full batch arrived, which means that more results may be waiting. */
    private boolean deliver(URI target, String token, List<Batch.Check> own) {
        List<CheckResult> waiting = results.unpushed();
        List<Batch.Result> fresh = waiting.stream().map(PushSender::toResult).toList();
        Batch batch = new Batch(own, fresh);
        if (!accepted(target, token, batch)) {
            return false;
        }
        List<UUID> delivered = waiting.stream().map(CheckResult::id).toList();
        results.markPushed(delivered);
        return waiting.size() == Batch.MAX_RESULTS;
    }

    /**
     * Only the answer of the receiving endpoint confirms a delivery: a redirect or the page of a proxy is
     * a success to the client, and the results would be lost.
     */
    private boolean accepted(URI target, String token, Batch batch) {
        try {
            var answer = pushClient
                    .post()
                    .uri(target)
                    .headers(headers -> headers.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(batch)
                    .retrieve()
                    .toBodilessEntity()
                    .getStatusCode();
            boolean confirmed = answer.isSameCodeAs(HttpStatus.NO_CONTENT);
            if (!confirmed) {
                log.warn("Statuses were not confirmed by {}: {}", target, answer);
            }
            return confirmed;
        } catch (RestClientException e) {
            log.warn("Could not deliver statuses to {}", target, e);
            return false;
        }
    }

    private List<Batch.Check> checks() {
        Map<String, CheckState> states = results.statesById();
        Predicate<String> planned = work.activeAt(clock.instant());
        return catalog.checks().stream()
                .map(check -> {
                    String key = CheckKey.local(check.id()).id();
                    CheckState state = states.get(key);
                    boolean paused = planned.test(check.id());
                    return toCheck(check, state, paused);
                })
                .toList();
    }

    private static Batch.Check toCheck(LocalCheck check, @Nullable CheckState state, boolean planned) {
        CheckStatus current = state == null ? CheckStatus.UNKNOWN : state.status();
        return new Batch.Check(
                check.id(),
                check.kind(),
                check.name(),
                check.group(),
                check.target(),
                planned ? CheckStatus.MAINTENANCE : current,
                state == null ? null : state.since(),
                state == null ? null : state.checkedAt(),
                state == null ? null : state.durationMs(),
                state == null ? null : state.message());
    }

    private static Batch.Result toResult(CheckResult result) {
        return new Batch.Result(
                result.id(),
                result.checkId(),
                result.observedAt(),
                result.status(),
                result.durationMs(),
                result.message(),
                result.maintenance());
    }
}
