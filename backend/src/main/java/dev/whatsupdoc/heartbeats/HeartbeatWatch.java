package dev.whatsupdoc.heartbeats;

import dev.whatsupdoc.results.Writes;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Looks regularly for what a job did not say: a missing ping or a run that never ended. */
@Component
@RequiredArgsConstructor
class HeartbeatWatch {

    private final WhatsUpDocProperties properties;
    private final CheckCatalog catalog;
    private final HeartbeatRunRepository runs;
    private final HeartbeatService service;
    private final Writes writes;
    private final Clock clock;

    @Scheduled(fixedDelayString = "PT5S")
    void check() {
        properties.heartbeats().keySet().forEach(id -> catalog.find(id).ifPresent(service::settle));
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT2M")
    void removeExpired() {
        Duration kept = properties.retention().results();
        Instant limit = clock.instant().minus(kept);
        writes.run(() -> runs.deleteByCreatedAtBefore(limit));
    }
}
