package dev.whatsupdoc.settings;

import jakarta.validation.constraints.NotEmpty;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;

/** A repeating window ({@code cron} and {@code duration}) or a one-off one ({@code from} and {@code to}). */
public record MaintenanceSettings(
        @NotEmpty Set<String> checks,
        @Nullable String cron,
        @Nullable Duration duration,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @Nullable
        LocalDateTime from,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @Nullable
        LocalDateTime to) {

    public MaintenanceSettings {
        boolean repeating = cron != null && duration != null && from == null && to == null;
        boolean once = cron == null && duration == null && from != null && to != null;
        SettingsRules.require(repeating || once, "maintenance needs either cron and duration, or from and to");
        requireReachable(cron, duration, from, to);
    }

    /** A window that can never open would be ignored without a word. */
    private static void requireReachable(
            @Nullable String cron,
            @Nullable Duration duration,
            @Nullable LocalDateTime from,
            @Nullable LocalDateTime to) {
        if (cron != null) {
            SettingsRules.requireCron(cron, "invalid maintenance cron '" + cron + "'");
        }
        boolean lasts = duration == null || duration.isPositive();
        SettingsRules.require(lasts, "maintenance duration must be positive");
        boolean ordered = from == null || to == null || to.isAfter(from);
        SettingsRules.require(ordered, "maintenance 'to' must be after 'from'");
    }
}
