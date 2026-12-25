package dev.whatsupdoc.sync;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.CheckResult;
import dev.whatsupdoc.results.CheckState;
import dev.whatsupdoc.results.ResultRecorder;
import dev.whatsupdoc.results.Writes;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Stores one batch of one source. The source comes from its token, never from the content. */
@Component
@RequiredArgsConstructor
public class IngestService {

    private final Writes writes;

    private final ResultRecorder recorder;

    private final RemoteCheckRepository checks;

    private final SourceSeenRepository seen;

    private final Clock clock;

    public void ingest(String source, Batch batch) {
        writes.run(() -> {
            Instant now = clock.instant();
            removeGone(source, batch.checks());
            batch.checks().forEach(check -> store(source, check, now));
            batch.results().forEach(result -> recorder.importResult(toResult(source, result)));
            Long version = seen.findById(source).map(SourceSeen::version).orElse(null);
            seen.save(new SourceSeen(source, now, version));
        });
    }

    private void removeGone(String source, List<Batch.Check> present) {
        Set<String> ids = present.stream().map(Batch.Check::id).collect(Collectors.toSet());
        checks.findBySourceOrderById(source).stream()
                .filter(known -> !ids.contains(known.checkId()))
                .forEach(known -> {
                    checks.delete(known);
                    recorder.removeState(new CheckKey(source, known.checkId()));
                });
    }

    private void store(String source, Batch.Check check, Instant now) {
        CheckKey key = new CheckKey(source, check.id());
        Long version = checks.findById(key.id()).map(RemoteCheck::version).orElse(null);
        RemoteCheck remote = RemoteCheck.of(key, check, version);
        checks.save(remote);
        recorder.importState(toState(key, check, now));
    }

    private static CheckState toState(CheckKey key, Batch.Check check, Instant now) {
        Instant since = Objects.requireNonNullElse(check.since(), now);
        Instant checkedAt = Objects.requireNonNullElse(check.checkedAt(), now);
        return new CheckState(
                key.id(),
                key.source(),
                key.checkId(),
                check.status(),
                since,
                checkedAt,
                check.durationMs(),
                check.message(),
                0,
                null);
    }

    private static CheckResult toResult(String source, Batch.Result result) {
        return new CheckResult(
                result.id(),
                source,
                result.checkId(),
                result.observedAt(),
                result.status(),
                result.durationMs(),
                result.message(),
                result.maintenance(),
                true);
    }
}
