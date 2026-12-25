package dev.whatsupdoc.settings;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.springframework.scheduling.support.CronExpression;

/** Rules that involve more than one field or section of the configuration. */
final class SettingsRules {

    private static final Pattern ID = Pattern.compile("[a-z0-9-]{1,64}");

    /** The name of this instance in the results; no source may take it. */
    private static final String LOCAL_SOURCE = "local";

    private static final LocalDateTime ANY_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);

    private SettingsRules() {}

    static void checkIds(Map<String, ?> http, Map<String, ?> ports, Map<String, ?> heartbeats) {
        List<String> ids = new ArrayList<>(http.keySet());
        ids.addAll(ports.keySet());
        ids.addAll(heartbeats.keySet());
        ids.forEach(SettingsRules::requireId);
        require(ids.size() <= LocalCheck.MAX_CHECKS, "at most " + LocalCheck.MAX_CHECKS + " checks fit one instance");
        Set<String> seen = new HashSet<>();
        for (String id : ids) {
            require(seen.add(id), "check id '" + id + "' is used twice");
        }
    }

    static void checkSources(Map<String, SourceSettings> sources) {
        sources.keySet().forEach(SettingsRules::requireId);
        require(!sources.containsKey(LOCAL_SOURCE), "'local' is reserved and cannot be a source name");
    }

    static void checkChannels(Map<String, ?> notifications) {
        notifications.keySet().forEach(SettingsRules::requireId);
    }

    static void checkMaintenance(
            Map<String, MaintenanceSettings> maintenance,
            Map<String, ?> http,
            Map<String, ?> ports,
            Map<String, ?> heartbeats) {
        Set<String> known = new HashSet<>(http.keySet());
        known.addAll(ports.keySet());
        known.addAll(heartbeats.keySet());
        for (MaintenanceSettings window : maintenance.values()) {
            for (String check : window.checks()) {
                require(known.contains(check), "maintenance refers to an unknown check '" + check + "'");
            }
        }
    }

    static void checkHeartbeatToken(@Nullable String token, Map<String, ?> heartbeats) {
        if (token == null) {
            require(heartbeats.isEmpty(), "heartbeat-token is required when heartbeats are configured");
            return;
        }
        Secrets.requireResolved(token, "heartbeat-token");
    }

    static void checkPauseToken(@Nullable String token) {
        if (token != null) {
            Secrets.requireResolved(token, "pause-token");
        }
    }

    static void checkTokensAreDistinct(
            @Nullable String heartbeatToken, @Nullable String pauseToken, Map<String, SourceSettings> sources) {
        List<String> tokens = new ArrayList<>();
        if (heartbeatToken != null) {
            tokens.add(heartbeatToken);
        }
        if (pauseToken != null) {
            tokens.add(pauseToken);
        }
        sources.values().forEach(source -> tokens.add(source.token()));
        int distinct = new HashSet<>(tokens).size();
        require(distinct == tokens.size(), "every source, the heartbeats and the pause need a different token");
    }

    /** A cron that parses but never fires, such as 30 February, would switch its job off in silence. */
    static void requireCron(String cron, String message) {
        require(CronExpression.isValidExpression(cron), message);
        CronExpression expression = CronExpression.parse(cron);
        require(expression.next(ANY_TIME) != null, message);
    }

    private static void requireId(String id) {
        boolean valid = ID.matcher(id).matches();
        require(valid, "'" + id + "' is not a valid id: use a-z, 0-9 and '-', at most 64 characters");
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
