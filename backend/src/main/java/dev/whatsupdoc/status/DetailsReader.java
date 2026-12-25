package dev.whatsupdoc.status;

import dev.whatsupdoc.heartbeats.HeartbeatRun;
import dev.whatsupdoc.heartbeats.HeartbeatRuns;
import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.CheckResult;
import dev.whatsupdoc.results.ResultQueries;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.CheckKind;
import dev.whatsupdoc.sync.Sources;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DetailsReader {

    private final CheckCatalog catalog;

    private final Sources sources;

    private final ResultQueries results;

    private final HeartbeatRuns runs;

    /** Empty when the status page shows no such check. */
    public Optional<CheckDetails> details(String source, String checkId) {
        if (!exists(source, checkId)) {
            return Optional.empty();
        }
        List<CheckDetails.Result> latest = results.latest(new CheckKey(source, checkId)).stream()
                .map(DetailsReader::result)
                .toList();
        return Optional.of(new CheckDetails(latest, jobRuns(source, checkId)));
    }

    private boolean exists(String source, String checkId) {
        if (CheckKey.LOCAL.equals(source)) {
            return catalog.find(checkId).isPresent();
        }
        return sources.find(source).isPresent()
                && sources.checksOf(source).stream()
                        .anyMatch(check -> check.checkId().equals(checkId));
    }

    private List<CheckDetails.Run> jobRuns(String source, String checkId) {
        boolean job = CheckKey.LOCAL.equals(source)
                && catalog.find(checkId)
                        .filter(check -> check.kind() == CheckKind.HEARTBEAT)
                        .isPresent();
        return job ? runs.latest(checkId).stream().map(DetailsReader::run).toList() : List.of();
    }

    private static CheckDetails.Result result(CheckResult result) {
        return new CheckDetails.Result(
                result.observedAt(), result.status(), result.durationMs(), result.message(), result.maintenance());
    }

    private static CheckDetails.Run run(HeartbeatRun run) {
        Long duration = millis(run.duration());
        return new CheckDetails.Run(
                run.receivedAt(), run.finishedAt(), run.dueAt(), duration, run.outcome(), run.message());
    }

    private static @Nullable Long millis(@Nullable Duration duration) {
        return duration == null ? null : duration.toMillis();
    }
}
