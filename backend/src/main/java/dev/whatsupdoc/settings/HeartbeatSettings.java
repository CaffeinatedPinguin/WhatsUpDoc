package dev.whatsupdoc.settings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** A job that must report by itself at the times of a Spring cron expression (with seconds). */
public record HeartbeatSettings(
        @NotBlank @Size(max = LocalCheck.MAX_NAME) String name,

        @DefaultValue("Inne") @Size(max = LocalCheck.MAX_NAME)
        String group,

        @NotBlank String cron,
        @DefaultValue("10m") Duration grace,
        @Nullable Duration maxDuration) {

    public HeartbeatSettings {
        SettingsRules.requireCron(cron, name + ": invalid cron '" + cron + "'");
        boolean patient = !grace.isNegative();
        SettingsRules.require(patient, name + ": grace must not be negative");
        boolean bounded = maxDuration == null || maxDuration.isPositive();
        SettingsRules.require(bounded, name + ": max-duration must be positive");
    }
}
