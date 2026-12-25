package dev.whatsupdoc.settings;

import jakarta.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Every check of this instance, in the order of the configuration file. */
@Component
@RequiredArgsConstructor
public class CheckCatalog {

    private final WhatsUpDocProperties properties;

    /** Built once: the configuration does not change before a restart. */
    private final Map<String, LocalCheck> checks = new LinkedHashMap<>();

    @PostConstruct
    void build() {
        properties.http().forEach((id, check) -> checks.put(id, http(id, check)));
        properties.ports().forEach((id, check) -> checks.put(id, ports(id, check)));
        properties.heartbeats().forEach((id, check) -> checks.put(id, heartbeat(id, check)));
    }

    public List<LocalCheck> checks() {
        return List.copyOf(checks.values());
    }

    public Optional<LocalCheck> find(String id) {
        return Optional.ofNullable(checks.get(id));
    }

    private static LocalCheck http(String id, HttpCheckSettings check) {
        String target = check.url().toString();
        return new LocalCheck(id, CheckKind.HTTP, check.name(), check.group(), target, check.failureThreshold());
    }

    private static LocalCheck ports(String id, PortCheckSettings check) {
        String target = check.host() + " (porty " + String.join(", ", check.ports()) + ")";
        return new LocalCheck(id, CheckKind.PORTS, check.name(), check.group(), target, check.failureThreshold());
    }

    /** A job reports its own failure, so the first one already counts. */
    private static LocalCheck heartbeat(String id, HeartbeatSettings check) {
        String target = "heartbeat " + check.cron();
        return new LocalCheck(id, CheckKind.HEARTBEAT, check.name(), check.group(), target, 1);
    }
}
