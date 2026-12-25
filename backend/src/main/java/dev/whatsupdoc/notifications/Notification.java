package dev.whatsupdoc.notifications;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;

/** A notification waiting in the database until a channel accepts it. */
public record Notification(
        @Id UUID id,
        String channel,
        String title,
        String body,
        Instant createdAt,
        Instant nextAttemptAt,
        int attempts,
        State state) {

    private static final int MAX_TITLE = 250;

    private static final int MAX_BODY = 1024;

    private static final Duration RETRY_STEP = Duration.ofSeconds(30);

    private static final Duration LONGEST_WAIT = Duration.ofMinutes(10);

    private static final Duration GIVE_UP_AFTER = Duration.ofHours(24);

    static Notification pending(String channel, Alert alert, Instant now) {
        String title = shorten(alert.title(), MAX_TITLE);
        String body = shorten(alert.body(), MAX_BODY);
        return new Notification(UUID.randomUUID(), channel, title, body, now, now, 0, State.PENDING);
    }

    Notification after(Delivery delivery, Instant now) {
        State next = switch (delivery) {
            case SENT -> State.SENT;
            case REJECTED -> State.FAILED;
            case RETRY -> expired(now) ? State.FAILED : State.PENDING;
        };
        int tries = attempts + 1;
        Duration wait = RETRY_STEP.multipliedBy(tries);
        Duration capped = wait.compareTo(LONGEST_WAIT) > 0 ? LONGEST_WAIT : wait;
        Instant later = now.plus(capped);
        return new Notification(id, channel, title, body, createdAt, later, tries, next);
    }

    Alert alert() {
        return new Alert(title, body);
    }

    private boolean expired(Instant now) {
        return createdAt.plus(GIVE_UP_AFTER).isBefore(now);
    }

    private static String shorten(String text, int limit) {
        return text.length() <= limit ? text : text.substring(0, limit);
    }

    public enum State {
        PENDING,
        SENT,
        FAILED
    }
}
