package dev.whatsupdoc.notifications;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.StateObserved;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.event.EventListener;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.stereotype.Component;

/**
 * Queues one notification per channel when a check changes between working, warning and down. It runs in the
 * transaction of the result, so a change is never stored without its alert. Nothing is sent during planned
 * work; a change that outlasts it is reported when it ends.
 */
@Component
@RequiredArgsConstructor
class AlertPlanner {

    private final AlertStateRepository states;

    private final JdbcAggregateTemplate aggregates;

    private final WhatsUpDocProperties properties;

    private final Clock clock;

    @EventListener
    void onState(StateObserved observed) {
        if (observed.maintenance() || !alertable(observed.status())) {
            return;
        }
        String id = observed.key().id();
        AlertState previous = states.findById(id).orElse(null);
        if (previous == null || previous.status() != observed.status()) {
            announce(id, observed, previous);
        }
    }

    /** A check that is up the first time it is seen is remembered without an alert. */
    private void announce(String id, StateObserved observed, @Nullable AlertState previous) {
        Long version = previous == null ? null : previous.version();
        states.save(new AlertState(id, observed.status(), version));
        if (previous != null || observed.status() != CheckStatus.UP) {
            enqueue(observed);
        }
    }

    private void enqueue(StateObserved observed) {
        Alert alert = new Alert(title(observed), body(observed));
        Instant now = clock.instant();
        properties.notifications().keySet().forEach(channel -> {
            Notification notification = Notification.pending(channel, alert, now);
            aggregates.insert(notification);
        });
    }

    private static boolean alertable(CheckStatus status) {
        return status == CheckStatus.UP || status == CheckStatus.WARN || status == CheckStatus.DOWN;
    }

    private static String title(StateObserved observed) {
        String state = switch (observed.status()) {
            case UP -> "● działa";
            case WARN -> "▲ uwaga";
            case DOWN -> "✖ awaria";
            case UNKNOWN, MAINTENANCE -> "?";
        };
        return state + ": " + observed.name();
    }

    private static String body(StateObserved observed) {
        String message = observed.message();
        // Only a recovery has no message.
        return Objects.requireNonNullElse(message, "Znowu działa");
    }
}
