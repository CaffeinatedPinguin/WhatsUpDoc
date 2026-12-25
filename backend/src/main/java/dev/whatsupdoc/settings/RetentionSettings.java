package dev.whatsupdoc.settings;

import java.time.Duration;
import org.springframework.boot.context.properties.bind.DefaultValue;

public record RetentionSettings(
        @DefaultValue("14d") Duration results,
        @DefaultValue("400d") Duration summaries) {

    /** Zero or less would delete everything at the next cleanup. */
    public RetentionSettings {
        boolean kept = results.isPositive() && summaries.isPositive();
        SettingsRules.require(kept, "retention times must be positive");
    }
}
