package dev.whatsupdoc.heartbeats;

import dev.whatsupdoc.settings.HeartbeatSettings;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.scheduling.support.CronExpression;

/** Every rule of time of a job: which deadlines passed, which ping answers one, when a run is too long. */
final class HeartbeatEvaluator {

    /** The clocks of the job and of this server may differ a little. */
    private static final Duration EARLY_TOLERANCE = Duration.ofMinutes(1);

    private HeartbeatEvaluator() {}

    private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * From when the deadlines of a job are this process's to judge. A job never heard of is not judged for a
     * window that opened before the start; a known one is, while the window is still open, so a restart does
     * not lose a deadline.
     */
    static Instant watchedSince(Instant started, boolean known, Duration grace) {
        return known ? started.minus(grace) : started;
    }

    /** The moment after which deadlines are still to be judged. */
    static Instant judgedUntil(Instant watchedSince, @Nullable Instant settled) {
        return settled != null && settled.isAfter(watchedSince) ? settled : watchedSince;
    }

    static String missedMessage(Instant due, ZoneId zone) {
        return "Brak pingu dla terminu " + DUE_FORMAT.format(due.atZone(zone));
    }

    static String overrunMessage(Duration limit) {
        String readable = limit.toSecondsPart() == 0 ? limit.toMinutes() + " min" : limit.toSeconds() + " s";
        return "Brak zakończenia w ciągu " + readable;
    }

    /** The deadlines after {@code from} whose whole window is over. */
    static List<Instant> overdue(HeartbeatSettings settings, ZoneId zone, Instant from, Instant now) {
        CronExpression cron = CronExpression.parse(settings.cron());
        List<Instant> dues = new ArrayList<>();
        ZonedDateTime start = from.atZone(zone);
        ZonedDateTime due = cron.next(start);
        while (due != null && due.toInstant().plus(settings.grace()).isBefore(now)) {
            dues.add(due.toInstant());
            due = cron.next(due);
        }
        return dues;
    }

    /** The window in which a ping counts for a deadline. */
    static Window window(Instant due, Duration grace) {
        return new Window(due.minus(EARLY_TOLERANCE), due.plus(grace));
    }

    /** The oldest of the runs that did not answer an earlier deadline: one run answers one. */
    static Optional<HeartbeatRun> answer(List<HeartbeatRun> begun, List<HeartbeatRun> ended) {
        return Stream.concat(begun.stream(), ended.stream()).min(Comparator.comparing(HeartbeatRun::createdAt));
    }

    static boolean outran(HeartbeatRun run, Duration maxDuration, Instant now) {
        Instant received = run.receivedAt();
        return received != null && received.plus(maxDuration).isBefore(now);
    }

    record Window(Instant from, Instant to) {}
}
