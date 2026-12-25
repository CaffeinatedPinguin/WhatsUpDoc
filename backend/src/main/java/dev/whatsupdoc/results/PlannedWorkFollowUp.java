package dev.whatsupdoc.results;

import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import java.time.Clock;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Announces again the state of every own check that is not under planned work. A change that happened
 * during a pause or a window is so heard of when it ends, not only at the next result, which may be a day
 * later. Listeners ignore a state they already know.
 */
@Component
@RequiredArgsConstructor
class PlannedWorkFollowUp {

    private final Writes writes;
    private final CheckStateRepository states;
    private final CheckCatalog catalog;
    private final PlannedWork work;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Scheduled(fixedDelayString = "PT5S")
    void announce() {
        writes.run(() -> {
            Predicate<String> planned = work.activeAt(clock.instant());
            catalog.checks().stream().filter(check -> !planned.test(check.id())).forEach(this::announce);
        });
    }

    private void announce(LocalCheck check) {
        CheckKey key = CheckKey.local(check.id());
        states.findById(key.id()).ifPresent(state -> {
            StateObserved observed = new StateObserved(key, check.name(), state.status(), state.message(), false);
            events.publishEvent(observed);
        });
    }
}
