package dev.whatsupdoc.results;

import java.time.Duration;
import org.jspecify.annotations.Nullable;

/** What one probe or one job report observed: {@code UP}, {@code WARN} or {@code DOWN}. */
public record Outcome(
        CheckStatus status,
        @Nullable Duration duration,
        @Nullable String message) {

    /** What the message columns hold; a longer text would roll the whole result back. */
    public static final int MAX_MESSAGE = 1000;

    public Outcome {
        if (message != null && message.length() > MAX_MESSAGE) {
            message = message.substring(0, MAX_MESSAGE - 1) + "…";
        }
    }

    public static Outcome up(Duration duration) {
        return new Outcome(CheckStatus.UP, duration, null);
    }

    public static Outcome down(String message) {
        return new Outcome(CheckStatus.DOWN, null, message);
    }

    public @Nullable Long durationMillis() {
        return duration == null ? null : duration.toMillis();
    }
}
