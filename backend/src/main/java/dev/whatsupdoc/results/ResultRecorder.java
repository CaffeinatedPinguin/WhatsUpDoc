package dev.whatsupdoc.results;

import dev.whatsupdoc.settings.LocalCheck;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** The single entry for results, both of own checks and of the ones received from other instances. */
@Component
@RequiredArgsConstructor
public class ResultRecorder {

    private final Writes writes;

    private final CheckStateRepository states;

    private final History history;

    private final PlannedWork work;

    private final ApplicationEventPublisher events;

    private final Clock clock;

    /** Records an observation of an own check, computes its state and announces it. */
    public void record(LocalCheck check, Outcome outcome) {
        writes.run(() -> {
            Instant now = clock.instant();
            CheckKey key = CheckKey.local(check.id());
            CheckState previous = states.findById(key.id()).orElse(null);
            StateEvaluator.Observation observation = new StateEvaluator.Observation(now, check.failureThreshold());
            CheckState state = StateEvaluator.next(key, previous, outcome, observation);
            states.save(state);
            boolean planned = work.isActive(check.id(), now);
            history.add(result(key, outcome, now, planned));
            StateObserved observed = new StateObserved(key, check.name(), state.status(), state.message(), planned);
            events.publishEvent(observed);
        });
    }

    /** Replaces the state of a check of another instance with what that instance computed. */
    public void importState(CheckState state) {
        writes.run(() -> {
            Long version = states.findById(state.id()).map(CheckState::version).orElse(null);
            states.save(state.withVersion(version));
        });
    }

    public void importResult(CheckResult result) {
        writes.run(() -> history.add(result));
    }

    public void removeState(CheckKey key) {
        writes.run(() -> states.deleteById(key.id()));
    }

    private static CheckResult result(CheckKey key, Outcome outcome, Instant at, boolean maintenance) {
        return new CheckResult(
                UUID.randomUUID(),
                key.source(),
                key.checkId(),
                at,
                outcome.status(),
                outcome.durationMillis(),
                outcome.message(),
                maintenance,
                false);
    }
}
