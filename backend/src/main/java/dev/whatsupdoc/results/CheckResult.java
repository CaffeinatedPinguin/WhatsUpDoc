package dev.whatsupdoc.results;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;

/** One observation; {@code pushed} marks local results already delivered to the other instance. */
public record CheckResult(
        @Id UUID id,
        String source,
        String checkId,
        Instant observedAt,
        CheckStatus status,
        @Nullable Long durationMs,
        @Nullable String message,
        boolean maintenance,
        boolean pushed) {

    CheckResult markPushed() {
        return new CheckResult(id, source, checkId, observedAt, status, durationMs, message, maintenance, true);
    }
}
