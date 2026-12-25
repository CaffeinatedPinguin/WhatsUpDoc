package dev.whatsupdoc.results;

import dev.whatsupdoc.settings.RetentionSettings;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class Retention {

    private final Writes writes;
    private final History history;
    private final WhatsUpDocProperties properties;
    private final Clock clock;

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    void removeExpired() {
        Instant now = clock.instant();
        RetentionSettings retention = properties.retention();
        Instant resultLimit = now.minus(retention.results());
        // Hours are only shown for up to a week.
        Instant hourLimit = HistoryRange.WEEK.barStarts(now, properties.zone()).getFirst();
        Instant dayLimit = now.minus(retention.summaries());
        writes.run(() -> history.removeOlderThan(resultLimit, hourLimit, dayLimit));
    }
}
