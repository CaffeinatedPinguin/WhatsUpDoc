package dev.whatsupdoc.notifications;

import dev.whatsupdoc.results.Writes;
import dev.whatsupdoc.settings.ChannelSettings;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sends what waits in the queue; the call to a channel is outside every transaction. */
@Slf4j
@Component
@RequiredArgsConstructor
class Outbox {

    private final NotificationRepository notifications;

    private final List<NotificationChannel> channels;

    private final WhatsUpDocProperties properties;

    private final Writes writes;

    private final Clock clock;

    @Scheduled(fixedDelayString = "PT5S")
    void send() {
        notifications.findByStateOrderByCreatedAt(Notification.State.PENDING).stream()
                .collect(Collectors.groupingBy(Notification::channel))
                .values()
                .forEach(this::sendInOrder);
    }

    /** A later message never overtakes one that waits for its next try: "up" must not precede "down". */
    private void sendInOrder(List<Notification> queue) {
        for (Notification notification : queue) {
            boolean waits = notification.nextAttemptAt().isAfter(clock.instant());
            if (waits || send(notification) == Notification.State.PENDING) {
                return;
            }
        }
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT3M")
    void removeExpired() {
        Duration kept = properties.retention().results();
        Instant limit = clock.instant().minus(kept);
        writes.run(() -> notifications.deleteByCreatedAtBeforeAndStateNot(limit, Notification.State.PENDING));
    }

    private Notification.State send(Notification notification) {
        ChannelSettings settings = properties.notifications().get(notification.channel());
        Delivery delivery = settings == null ? Delivery.REJECTED : deliver(settings, notification.alert());
        Notification updated = notification.after(delivery, clock.instant());
        if (updated.state() == Notification.State.FAILED) {
            log.error("Gave up on notification '{}' for channel {}", updated.title(), updated.channel());
        }
        writes.run(() -> notifications.save(updated));
        return updated.state();
    }

    private Delivery deliver(ChannelSettings settings, Alert alert) {
        return channels.stream()
                .filter(channel -> channel.type() == settings.type())
                .findFirst()
                .map(channel -> channel.deliver(settings, alert))
                .orElse(Delivery.REJECTED);
    }
}
