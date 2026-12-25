package dev.whatsupdoc.heartbeats;

import static org.assertj.core.api.Assertions.assertThat;

import dev.whatsupdoc.settings.HeartbeatSettings;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HeartbeatEvaluatorTest {

    private static final Duration GRACE = Duration.ofMinutes(15);

    private static final Instant STARTED = Instant.parse("2026-06-10T01:05:00Z");

    @ParameterizedTest
    @CsvSource(textBlock = """
            false, ,                     2026-06-10T01:05:00Z
            true,  ,                     2026-06-10T00:50:00Z
            true,  2026-06-10T01:00:00Z, 2026-06-10T01:00:00Z
            true,  2026-06-01T01:00:00Z, 2026-06-10T00:50:00Z
            """)
    void aRestartKeepsTheWindowsThatAreStillOpenOfAKnownJob(boolean known, Instant settled, Instant from) {
        // given
        Instant since = HeartbeatEvaluator.watchedSince(STARTED, known, GRACE);

        // when
        Instant judgedUntil = HeartbeatEvaluator.judgedUntil(since, settled);

        // then
        assertThat(judgedUntil).isEqualTo(from);
    }

    @Test
    void onlyDeadlinesWhoseWindowIsOverAreOverdue() {
        // given
        var settings = new HeartbeatSettings("test", "g", "0 0 * * * *", GRACE, null);
        Instant from = Instant.parse("2026-06-10T00:30:00Z");

        // when
        Instant now = Instant.parse("2026-06-10T02:15:00Z");
        List<Instant> overdue = HeartbeatEvaluator.overdue(settings, ZoneId.of("UTC"), from, now);

        // then
        assertThat(overdue).containsExactly(Instant.parse("2026-06-10T01:00:00Z"));
    }
}
