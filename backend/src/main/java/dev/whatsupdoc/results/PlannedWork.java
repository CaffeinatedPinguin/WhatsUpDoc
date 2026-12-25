package dev.whatsupdoc.results;

import dev.whatsupdoc.settings.MaintenanceCalendar;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Work announced for checks: the windows of the configuration file and the pauses ordered over the API.
 * Pauses are stored, so a restart during the work keeps them.
 */
@Component
@RequiredArgsConstructor
public class PlannedWork {

    /** The target of a pause of the whole instance; no check id can be spelled like it. */
    public static final String EVERYTHING = "*";

    private final MaintenanceCalendar calendar;
    private final PauseRepository pauses;
    private final Writes writes;
    private final Clock clock;

    /** Tells for each check id whether its work is planned at that moment. */
    public Predicate<String> activeAt(Instant now) {
        Set<String> paused = pauses.findAll().stream()
                .filter(pause -> pause.holds(now))
                .map(Pause::id)
                .collect(Collectors.toSet());
        boolean all = paused.contains(EVERYTHING);
        return checkId -> all || paused.contains(checkId) || calendar.isActive(checkId, now);
    }

    public boolean isActive(String checkId, Instant now) {
        return activeAt(now).test(checkId);
    }

    public void pause(String target, @Nullable Duration duration) {
        writes.run(() -> {
            Instant endsAt = duration == null ? null : clock.instant().plus(duration);
            Long version = pauses.findById(target).map(Pause::version).orElse(null);
            pauses.save(new Pause(target, endsAt, version));
        });
    }

    public void resume(String target) {
        writes.run(() -> pauses.deleteById(target));
    }

    /** Ends the pause of the whole instance and of every single check. */
    public void resumeAll() {
        writes.run(pauses::deleteAll);
    }
}
