package dev.whatsupdoc.sync;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.PlannedWork;
import dev.whatsupdoc.results.StateObserved;
import dev.whatsupdoc.results.Writes;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Raises the alert when a source stops sending, and clears it when it sends again. */
@Component
@RequiredArgsConstructor
class SourceWatch {

    private static final String ALERT_ID = "-source";

    private final Sources sources;

    private final Writes writes;
    private final PlannedWork work;

    private final ApplicationEventPublisher events;

    private final Clock clock;

    /** When each silent source was first looked at, so a restart gives it a whole window to report. */
    private final Map<String, Instant> watchedSince = new HashMap<>();

    @Scheduled(fixedDelayString = "PT10S")
    void check() {
        sources.all().forEach(this::check);
    }

    private void check(Sources.Source source) {
        Instant now = clock.instant();
        Instant since = watchedSince.computeIfAbsent(source.id(), id -> now);
        Instant deadline = since.plus(source.staleAfter());
        boolean silent = source.stale() && deadline.isBefore(now);
        if (source.stale() && !silent) {
            return;
        }
        CheckStatus status = silent ? CheckStatus.DOWN : CheckStatus.UP;
        String message = silent ? "Instancja przestała wysyłać statusy" : null;
        CheckKey key = new CheckKey(source.id(), ALERT_ID);
        // Only a pause of the whole instance covers the sources.
        boolean planned = work.isActive(PlannedWork.EVERYTHING, now);
        StateObserved observed = new StateObserved(key, "Źródło " + source.name(), status, message, planned);
        writes.run(() -> events.publishEvent(observed));
    }
}
