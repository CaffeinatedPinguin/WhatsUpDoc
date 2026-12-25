package dev.whatsupdoc.heartbeats;

import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.results.ResultRecorder;
import dev.whatsupdoc.results.Writes;
import dev.whatsupdoc.settings.HeartbeatSettings;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import jakarta.annotation.PostConstruct;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.stereotype.Component;

/**
 * Turns the calls of a job, and its silence, into runs and results. What is overdue is judged before a new
 * call is taken in, so the outcome does not depend on whether the watch or the call came first.
 */
@Component
@RequiredArgsConstructor
public class HeartbeatService {

    private final Writes writes;
    private final HeartbeatRunRepository runs;
    private final JdbcAggregateTemplate aggregates;
    private final ResultRecorder recorder;
    private final Clock clock;
    private final WhatsUpDocProperties properties;

    private static final Ending RESTART =
            new Ending(RunOutcome.RESTARTED, "Nowy start przed zakończeniem poprzedniego");

    private Instant watchingSince = Instant.EPOCH;

    @PostConstruct
    void startWatching() {
        watchingSince = clock.instant();
    }

    public void start(LocalCheck check) {
        writes.run(() -> {
            settle(check);
            open(check).ifPresent(run -> close(check, run, RESTART));
            HeartbeatRun started = HeartbeatRun.start(check.id(), clock.instant());
            aggregates.insert(started);
        });
    }

    public void succeed(LocalCheck check, @Nullable String message) {
        complete(check, new Ending(RunOutcome.SUCCESS, message));
    }

    public void fail(LocalCheck check, @Nullable String message) {
        complete(check, new Ending(RunOutcome.FAILED, message == null ? "Zadanie zgłosiło błąd" : message));
    }

    /** Judges the runs that took too long and the deadlines that passed. */
    void settle(LocalCheck check) {
        writes.run(() -> {
            var heartbeats = properties.heartbeats();
            String id = check.id();
            HeartbeatSettings settings = Objects.requireNonNull(heartbeats.get(id));
            // A deadline is older news than a run that is too long by now.
            judgeDeadlines(check, settings);
            expireLongRun(check, settings);
        });
    }

    private void complete(LocalCheck check, Ending ending) {
        writes.run(() -> {
            settle(check);
            open(check).ifPresentOrElse(run -> close(check, run, ending), () -> completeWithoutOpenRun(check, ending));
        });
    }

    /** The end of a run that was never announced, or was already judged as too long. */
    private void completeWithoutOpenRun(LocalCheck check, Ending ending) {
        Optional<HeartbeatRun> late = runs.findFirstByCheckIdAndReceivedAtIsNotNullOrderByReceivedAtDesc(check.id())
                .filter(HeartbeatRun::awaitsItsEnd);
        if (late.isPresent() && ending.outcome() == RunOutcome.SUCCESS) {
            // The run stays timed out: a job that took too long does not turn green by ending.
            HeartbeatRun ended = late.get().endedLate(clock.instant());
            runs.save(ended);
            return;
        }
        HeartbeatRun run = late.orElseGet(() -> report(check));
        close(check, run, ending);
    }

    private Optional<HeartbeatRun> open(LocalCheck check) {
        return runs.findFirstByCheckIdAndReceivedAtIsNotNullAndOutcomeIsNull(check.id());
    }

    private HeartbeatRun report(LocalCheck check) {
        HeartbeatRun run = HeartbeatRun.report(check.id(), clock.instant());
        return aggregates.insert(run);
    }

    private void expireLongRun(LocalCheck check, HeartbeatSettings settings) {
        Duration maxDuration = settings.maxDuration();
        if (maxDuration == null) {
            return;
        }
        Instant now = clock.instant();
        open(check)
                .filter(run -> HeartbeatEvaluator.outran(run, maxDuration, now))
                .ifPresent(run -> expire(check, run, maxDuration));
    }

    private void expire(LocalCheck check, HeartbeatRun run, Duration maxDuration) {
        String message = HeartbeatEvaluator.overrunMessage(maxDuration);
        HeartbeatRun expired = run.timedOut(message);
        runs.save(expired);
        recorder.record(check, Outcome.down(message));
    }

    private void judgeDeadlines(LocalCheck check, HeartbeatSettings settings) {
        Duration grace = settings.grace();
        boolean known = runs.existsByCheckId(check.id());
        Instant settled = runs.findFirstByCheckIdAndDueAtIsNotNullOrderByDueAtDesc(check.id())
                .map(HeartbeatRun::dueAt)
                .orElse(null);
        Instant since = HeartbeatEvaluator.watchedSince(watchingSince, known, grace);
        Instant from = HeartbeatEvaluator.judgedUntil(since, settled);
        List<Instant> dues = HeartbeatEvaluator.overdue(settings, properties.zone(), from, clock.instant());
        dues.forEach(due -> judge(check, due, grace));
    }

    private void judge(LocalCheck check, Instant due, Duration grace) {
        var window = HeartbeatEvaluator.window(due, grace);
        List<HeartbeatRun> begun =
                runs.findByCheckIdAndDueAtIsNullAndReceivedAtBetween(check.id(), window.from(), window.to());
        List<HeartbeatRun> ended =
                runs.findByCheckIdAndDueAtIsNullAndFinishedAtBetween(check.id(), window.from(), window.to());
        Optional<HeartbeatRun> answer = HeartbeatEvaluator.answer(begun, ended);
        if (answer.isPresent()) {
            HeartbeatRun settled = answer.get().answering(due);
            runs.save(settled);
            return;
        }
        miss(check, due);
    }

    /** Records that a job did not call in time. */
    private void miss(LocalCheck check, Instant due) {
        HeartbeatRun run = HeartbeatRun.missed(check.id(), clock.instant(), due);
        aggregates.insert(run);
        var zone = properties.zone();
        String message = HeartbeatEvaluator.missedMessage(due, zone);
        recorder.record(check, Outcome.down(message));
    }

    /** Finishes a run and records what it means for the state of the check. */
    private void close(LocalCheck check, HeartbeatRun run, Ending ending) {
        HeartbeatRun finished = run.finish(clock.instant(), ending.outcome(), ending.message());
        runs.save(finished);
        Duration duration = finished.duration();
        String message = ending.message();
        var status = ending.outcome().status();
        Outcome outcome = new Outcome(status, duration, message);
        recorder.record(check, outcome);
    }

    private record Ending(RunOutcome outcome, @Nullable String message) {}
}
