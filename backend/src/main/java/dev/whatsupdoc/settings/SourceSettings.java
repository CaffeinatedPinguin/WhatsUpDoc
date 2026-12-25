package dev.whatsupdoc.settings;

import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Another instance that sends its statuses here; the token tells which one it is. */
public record SourceSettings(
        @Nullable String name,
        @NotBlank String token,
        @DefaultValue("5m") Duration staleAfter) {

    public SourceSettings {
        Secrets.requireResolved(token, "source token");
        boolean waits = staleAfter.isPositive();
        SettingsRules.require(waits, "source stale-after must be positive");
    }
}
