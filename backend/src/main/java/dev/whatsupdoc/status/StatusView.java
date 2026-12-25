package dev.whatsupdoc.status;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.HistoryRange;
import dev.whatsupdoc.settings.CheckKind;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The whole status page; {@code bars} are the start times of the bars every check has for the range. */
public record StatusView(
        String title,
        String zone,
        Instant generatedAt,
        HistoryRange range,
        List<Instant> bars,
        List<Source> sources,
        List<Check> checks) {

    public record Source(String id, String name, @Nullable Instant lastSeenAt, boolean stale) {}

    public record Check(
            String source,
            String id,
            CheckKind kind,
            String name,
            String group,
            String target,
            CheckStatus status,
            @Nullable Instant since,
            @Nullable Instant checkedAt,
            @Nullable Long durationMs,
            @Nullable String message,
            @Nullable Double availability,
            List<CheckStatus> history) {}
}
