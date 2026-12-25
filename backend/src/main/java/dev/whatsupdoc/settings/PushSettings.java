package dev.whatsupdoc.settings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Where this instance sends its own statuses, if anywhere. */
public record PushSettings(
        @NotNull URI url,
        @NotBlank String token,
        @DefaultValue("60s") Duration every) {

    public PushSettings {
        Secrets.requireResolved(token, "push token");
        boolean repeats = every.isPositive();
        SettingsRules.require(repeats, "push every must be positive");
    }
}
