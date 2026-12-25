package dev.whatsupdoc.sync;

import dev.whatsupdoc.settings.SourceSettings;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** What is known about the instances that send their statuses here. */
@Component
@RequiredArgsConstructor
public class Sources {

    private final WhatsUpDocProperties properties;

    private final SourceSeenRepository seen;

    private final RemoteCheckRepository checks;

    private final Clock clock;

    public List<Source> all() {
        return properties.sources().entrySet().stream()
                .map(entry -> source(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<RemoteCheck> checksOf(String source) {
        return checks.findBySourceOrderById(source);
    }

    public Optional<Source> find(String id) {
        SourceSettings configured = properties.sources().get(id);
        return Optional.ofNullable(configured).map(settings -> source(id, settings));
    }

    private Source source(String id, SourceSettings settings) {
        Instant now = clock.instant();
        Instant lastSeen = seen.findById(id).map(SourceSeen::seenAt).orElse(null);
        String name = Objects.requireNonNullElse(settings.name(), id);
        boolean stale = lastSeen == null || lastSeen.plus(settings.staleAfter()).isBefore(now);
        return new Source(id, name, lastSeen, stale, settings.staleAfter());
    }

    public record Source(String id, String name, @Nullable Instant lastSeenAt, boolean stale, Duration staleAfter) {}
}
