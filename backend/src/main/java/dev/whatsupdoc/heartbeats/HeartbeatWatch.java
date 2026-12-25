package dev.whatsupdoc.heartbeats;

import dev.whatsupdoc.results.Writes;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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

    /** The last judged deadline of a job outlives the retention, or a rare job would be judged anew. */
    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT2M")
    void removeExpired() {
        Duration kept = properties.retention().results();
        Instant limit = clock.instant().minus(kept);
        writes.run(() -> removeBefore(limit));
    }

    private void removeBefore(Instant limit) {
        List<UUID> judged = properties.heartbeats().keySet().stream()
                .map(runs::findFirstByCheckIdAndDueAtIsNotNullOrderByDueAtDesc)
                .flatMap(Optional::stream)
                .map(HeartbeatRun::id)
                .toList();
        if (judged.isEmpty()) {
            runs.deleteByCreatedAtBefore(limit);
        } else {
            runs.deleteByCreatedAtBeforeAndIdNotIn(limit, judged);
        }
    }
}
