package dev.whatsupdoc.settings;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

/** Answers whether a check is inside a planned maintenance window. */
@Component
@RequiredArgsConstructor
public class MaintenanceCalendar {

    private final WhatsUpDocProperties properties;

    public boolean isActive(String checkId, Instant now) {
        return properties.maintenance().values().stream()
                .filter(window -> window.checks().contains(checkId))
                .anyMatch(window -> covers(window, now));
    }

    private boolean covers(MaintenanceSettings window, Instant now) {
        ZonedDateTime local = now.atZone(properties.zone());
        String cron = window.cron();
        if (cron == null) {
            LocalDateTime time = local.toLocalDateTime();
            LocalDateTime from = Objects.requireNonNull(window.from());
            LocalDateTime to = Objects.requireNonNull(window.to());
            return !time.isBefore(from) && time.isBefore(to);
        }
        Duration duration = Objects.requireNonNull(window.duration());
        ZonedDateTime earliestStart = local.minus(duration);
        ZonedDateTime start = CronExpression.parse(cron).next(earliestStart);
        return start != null && !start.isAfter(local);
    }
}
