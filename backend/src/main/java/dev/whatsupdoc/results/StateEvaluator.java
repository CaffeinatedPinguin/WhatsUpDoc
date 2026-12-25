package dev.whatsupdoc.results;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A check turns {@code DOWN} only after {@code threshold} failures in a row. */
final class StateEvaluator {

    private StateEvaluator() {}

    static CheckState next(CheckKey key, @Nullable CheckState previous, Outcome outcome, Observation observation) {
        int failures = failures(previous, outcome);
        CheckStatus status = status(previous, outcome, failures >= observation.threshold());
        Instant at = observation.at();
        Instant since = previous != null && previous.status() == status ? previous.since() : at;
        Long version = previous == null ? null : previous.version();
        // A failure below the threshold leaves the check as it was, so its message would contradict the state.
        String message = status == outcome.status() ? outcome.message() : messageOf(previous);
        return new CheckState(
                key.id(),
                key.source(),
                key.checkId(),
                status,
                since,
                at,
                outcome.durationMillis(),
                message,
                failures,
                version);
    }

    private static @Nullable String messageOf(@Nullable CheckState previous) {
        return previous == null ? null : previous.message();
    }

    private static int failures(@Nullable CheckState previous, Outcome outcome) {
        if (outcome.status() != CheckStatus.DOWN) {
            return 0;
        }
        return previous == null ? 1 : previous.failures() + 1;
    }

    private static CheckStatus status(@Nullable CheckState previous, Outcome outcome, boolean reached) {
        if (outcome.status() != CheckStatus.DOWN || reached) {
            return outcome.status();
        }
        return previous == null ? CheckStatus.UNKNOWN : previous.status();
    }

    /** When the outcome was seen and how many failures in a row make the check down. */
    record Observation(Instant at, int threshold) {}
}
