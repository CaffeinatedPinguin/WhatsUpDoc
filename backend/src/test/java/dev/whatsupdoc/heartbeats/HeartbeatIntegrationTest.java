package dev.whatsupdoc.heartbeats;

import static org.assertj.core.api.Assertions.assertThat;

import dev.whatsupdoc.testsupport.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** "backup" is due at 03:00 Warsaw time (01:00 UTC in June) with 15 minutes of grace. */
class HeartbeatIntegrationTest extends IntegrationTest {

    private static final String TOKEN = "heartbeat-secret";

    @Autowired
    private HeartbeatWatch watch;

    @Autowired
    private HeartbeatRuns runs;

    @Test
    void aCallWithoutTheTokenIsRefused() {
        // when
        HttpStatusCode missing = ping("backup/success", "", "");
        HttpStatusCode wrong = ping("backup/success", "office-secret", "");

        // then
        assertThat(missing).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(wrong).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(state()).isNull();
    }

    @Test
    void anUnknownJobIsNotFound() {
        // when
        HttpStatusCode status = ping("blog/success", TOKEN, "");

        // then
        assertThat(status).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void aRunThatStartsAndSucceedsKeepsTheJobUpWithItsDuration() {
        // given
        assertThat(ping("backup/start", TOKEN, "")).isEqualTo(HttpStatus.NO_CONTENT);
        clock.advance(Duration.ofMinutes(12));

        // when
        HttpStatusCode status = ping("backup/success", TOKEN, "");

        // then
        assertThat(status).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(state()).isEqualTo("UP");
        assertThat(runs.latest("backup"))
                .singleElement()
                .satisfies(run -> assertThat(run.duration()).isEqualTo(Duration.ofMinutes(12)));
    }

    @Test
    void aReportedFailureCarriesItsMessage() {
        // when
        ping("backup/fail", TOKEN, "disk full");

        // then
        assertThat(state()).isEqualTo("DOWN");
        String message = jdbc.queryForObject("SELECT message FROM check_state", String.class);
        assertThat(message).isEqualTo("disk full");
    }

    @Test
    void aZeroByteInTheOutputOfAJobDoesNotLoseTheReport() {
        // when
        HttpStatusCode status = ping("backup/fail", TOKEN, "disk\0 full");

        // then
        assertThat(status).isEqualTo(HttpStatus.NO_CONTENT);
        String message = jdbc.queryForObject("SELECT message FROM check_state", String.class);
        assertThat(message).isEqualTo("disk full");
    }

    @Test
    void aSecondStartBeforeTheEndIsAnError() {
        // given
        ping("backup/start", TOKEN, "");

        // when
        ping("backup/start", TOKEN, "");

        // then
        assertThat(state()).isEqualTo("DOWN");
    }

    @Test
    void aMissingPingIsReportedOnceAfterTheGrace() {
        // given
        watch.check();
        clock.set(Instant.parse("2026-06-10T01:14:00Z"));
        watch.check();
        assertThat(state()).isNull();

        // when
        clock.set(Instant.parse("2026-06-10T01:16:00Z"));
        watch.check();
        watch.check();

        // then
        assertThat(state()).isEqualTo("DOWN");
        assertThat(runs.latest("backup")).extracting(HeartbeatRun::outcome).containsExactly(RunOutcome.MISSED);
    }

    @Test
    void aPingInsideTheWindowSatisfiesTheSchedule() {
        // given
        watch.check();
        clock.set(Instant.parse("2026-06-10T01:05:00Z"));
        ping("backup/success", TOKEN, "");

        // when
        clock.set(Instant.parse("2026-06-10T01:30:00Z"));
        watch.check();

        // then
        assertThat(state()).isEqualTo("UP");
    }

    @Test
    void aRunThatNeverEndsTimesOut() {
        // given
        ping("backup/start", TOKEN, "");

        // when
        Duration pastTheLimit = Duration.ofHours(2).plusSeconds(1);
        clock.advance(pastTheLimit);
        watch.check();

        // then
        assertThat(state()).isEqualTo("DOWN");
        assertThat(runs.latest("backup")).extracting(HeartbeatRun::outcome).contains(RunOutcome.TIMED_OUT);
        String message = jdbc.queryForObject("SELECT message FROM check_state", String.class);
        assertThat(message).isEqualTo("Brak zakończenia w ciągu 120 min");
    }

    @Test
    void aSuccessAfterTheDeadlineStaysGreenButTheMissIsRemembered() {
        // given
        clock.set(Instant.parse("2026-06-10T01:20:00Z"));

        // when
        ping("backup/success", TOKEN, "");
        watch.check();

        // then
        assertThat(state()).isEqualTo("UP");
        assertThat(runs.latest("backup"))
                .extracting(HeartbeatRun::outcome)
                .containsExactlyInAnyOrder(RunOutcome.MISSED, RunOutcome.SUCCESS);
    }

    @Test
    void oneCallDoesNotAnswerTwoDeadlines() {
        // given
        clock.set(Instant.parse("2026-06-10T01:05:00Z"));
        ping("backup/success", TOKEN, "");
        clock.set(Instant.parse("2026-06-10T01:16:00Z"));
        watch.check();

        // when
        clock.set(Instant.parse("2026-06-11T01:16:00Z"));
        watch.check();

        // then
        assertThat(state()).isEqualTo("DOWN");
    }

    @Test
    void theLastJudgedDeadlineOutlivesTheRetention() {
        // given
        clock.set(Instant.parse("2026-06-10T01:05:00Z"));
        ping("backup/success", TOKEN, "");
        clock.set(Instant.parse("2026-06-10T01:16:00Z"));
        watch.check();
        clock.set(Instant.parse("2026-06-11T01:05:00Z"));
        ping("backup/success", TOKEN, "");
        clock.set(Instant.parse("2026-06-11T01:16:00Z"));
        watch.check();

        // when
        clock.advance(Duration.ofDays(15));
        watch.removeExpired();

        // then
        assertThat(runs.latest("backup"))
                .singleElement()
                .extracting(HeartbeatRun::dueAt)
                .isEqualTo(Instant.parse("2026-06-11T01:00:00Z"));
    }

    @Test
    void oldRunsGoWhenNoDeadlineWasJudged() {
        // given
        ping("backup/success", TOKEN, "");

        // when
        clock.advance(Duration.ofDays(15));
        watch.removeExpired();

        // then
        assertThat(runs.latest("backup")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"false", "true"})
    void aRunThatEndsAfterItsLimitStaysFailed(boolean watchedFirst) {
        // given
        ping("backup/start", TOKEN, "");
        Duration beyondTheLimit = Duration.ofHours(2).plusSeconds(1);
        clock.advance(beyondTheLimit);
        if (watchedFirst) {
            watch.check();
        }

        // when
        ping("backup/success", TOKEN, "");

        // then
        assertThat(state()).isEqualTo("DOWN");
        assertThat(runs.latest("backup"))
                .filteredOn(run -> run.outcome() == RunOutcome.TIMED_OUT)
                .singleElement()
                .satisfies(run -> assertThat(run.finishedAt()).isNotNull());
    }

    private HttpStatusCode ping(String path, String token, String body) {
        return api().post()
                .uri("/api/heartbeats/" + path)
                .headers(headers -> {
                    if (!token.isEmpty()) {
                        headers.setBearerAuth(token);
                    }
                })
                .body(body)
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();
    }

    private @Nullable String state() {
        return jdbc.query(
                "SELECT status FROM check_state WHERE id = 'local/backup'",
                result -> result.next() ? result.getString(1) : null);
    }
}
