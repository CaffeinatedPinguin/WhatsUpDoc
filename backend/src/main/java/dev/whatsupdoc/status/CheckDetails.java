package dev.whatsupdoc.status;

import dev.whatsupdoc.heartbeats.RunOutcome;
import dev.whatsupdoc.results.CheckStatus;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The latest results of one check and, for a job, its runs. */
public record CheckDetails(List<Result> results, List<Run> runs) {

    public record Result(
            Instant at,
            CheckStatus status,
            @Nullable Long durationMs,
            @Nullable String message,
            boolean maintenance) {}

    public record Run(
            @Nullable Instant startedAt,
            @Nullable Instant finishedAt,
            @Nullable Instant dueAt,
            @Nullable Long durationMs,
            @Nullable RunOutcome outcome,
            @Nullable String message) {}
}
