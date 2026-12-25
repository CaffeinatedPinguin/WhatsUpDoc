package dev.whatsupdoc.heartbeats;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;

/**
 * One run of a job. An open run has {@code receivedAt} and no {@code outcome}; a missed one has no call
 * at all, only the time it was due. {@code dueAt} of a run that was called is the deadline it answered.
 */
public record HeartbeatRun(
        @Id UUID id,
        String checkId,
        Instant createdAt,
        @Nullable Instant receivedAt,
        @Nullable Instant finishedAt,
        @Nullable Instant dueAt,
        boolean started,
        @Nullable RunOutcome outcome,
        @Nullable String message) {

    static HeartbeatRun start(String checkId, Instant now) {
        return new HeartbeatRun(UUID.randomUUID(), checkId, now, now, null, null, true, null, null);
    }

    static HeartbeatRun report(String checkId, Instant now) {
        return new HeartbeatRun(UUID.randomUUID(), checkId, now, now, null, null, false, null, null);
    }

    static HeartbeatRun missed(String checkId, Instant now, Instant due) {
        return new HeartbeatRun(UUID.randomUUID(), checkId, now, null, null, due, false, RunOutcome.MISSED, null);
    }

    HeartbeatRun finish(Instant now, RunOutcome result, @Nullable String text) {
        return new HeartbeatRun(id, checkId, createdAt, receivedAt, now, dueAt, started, result, text);
    }

    /** Judged as too long while the job may still be running, so there is no end yet. */
    HeartbeatRun timedOut(String text) {
        return new HeartbeatRun(id, checkId, createdAt, receivedAt, null, dueAt, started, RunOutcome.TIMED_OUT, text);
    }

    boolean awaitsItsEnd() {
        return outcome == RunOutcome.TIMED_OUT && finishedAt == null;
    }

    HeartbeatRun endedLate(Instant now) {
        return new HeartbeatRun(id, checkId, createdAt, receivedAt, now, dueAt, started, outcome, message);
    }

    HeartbeatRun answering(Instant due) {
        return new HeartbeatRun(id, checkId, createdAt, receivedAt, finishedAt, due, started, outcome, message);
    }

    /** Known only for a run that was announced with a start. */
    public @Nullable Duration duration() {
        if (!started || receivedAt == null || finishedAt == null) {
            return null;
        }
        return Duration.between(receivedAt, finishedAt);
    }
}
