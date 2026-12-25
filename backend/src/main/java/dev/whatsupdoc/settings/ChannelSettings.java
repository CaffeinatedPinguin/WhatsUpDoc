package dev.whatsupdoc.settings;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** One notification target; which fields it needs depends on its type. */
public record ChannelSettings(
        @NotNull ChannelType type,
        @Nullable String token,
        @Nullable String user,

        @DefaultValue("https://api.pushover.net/1/messages.json")
        URI url) {

    public ChannelSettings {
        if (type == ChannelType.PUSHOVER) {
            requireSecret(token, "pushover token");
            requireSecret(user, "pushover user");
        }
    }

    private static void requireSecret(@Nullable String value, String name) {
        Secrets.requireResolved(Objects.requireNonNullElse(value, ""), name);
    }
}
