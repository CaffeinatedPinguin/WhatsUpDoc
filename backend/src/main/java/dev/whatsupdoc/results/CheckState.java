package dev.whatsupdoc.results;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** The current state of a check, one row per check. */
public record CheckState(
        @Id String id,
        String source,
        String checkId,
        CheckStatus status,
        Instant since,
        Instant checkedAt,
        @Nullable Long durationMs,
        @Nullable String message,
        int failures,
        @Version @Nullable Long version) {

    public CheckState withVersion(@Nullable Long newVersion) {
        return new CheckState(id, source, checkId, status, since, checkedAt, durationMs, message, failures, newVersion);
    }
}
