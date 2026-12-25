package dev.whatsupdoc.settings;

import jakarta.validation.Valid;
import java.time.ZoneId;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * The whole configuration of one instance, read once from the file kept in git. A misspelled field or a
 * contradiction stops the start instead of being ignored.
 */
@ConfigurationProperties(prefix = "whatsupdoc", ignoreUnknownFields = false)
@Validated
public record WhatsUpDocProperties(
        @DefaultValue("Status") String title,
        @DefaultValue("UTC") ZoneId zone,
        @Nullable String heartbeatToken,
        @Nullable String pauseToken,
        @DefaultValue Map<String, @Valid HttpCheckSettings> http,
        @DefaultValue Map<String, @Valid PortCheckSettings> ports,
        @DefaultValue Map<String, @Valid HeartbeatSettings> heartbeats,
        @DefaultValue Map<String, @Valid MaintenanceSettings> maintenance,
        @DefaultValue Map<String, @Valid ChannelSettings> notifications,
        @DefaultValue Map<String, @Valid SourceSettings> sources,
        @Valid @Nullable PushSettings push,
        @DefaultValue RetentionSettings retention) {

    public WhatsUpDocProperties {
        SettingsRules.checkIds(http, ports, heartbeats);
        SettingsRules.checkSources(sources);
        SettingsRules.checkChannels(notifications);
        SettingsRules.checkMaintenance(maintenance, http, ports, heartbeats);
        SettingsRules.checkHeartbeatToken(heartbeatToken, heartbeats);
        SettingsRules.checkPauseToken(pauseToken);
        SettingsRules.checkTokensAreDistinct(heartbeatToken, pauseToken, sources);
    }
}
