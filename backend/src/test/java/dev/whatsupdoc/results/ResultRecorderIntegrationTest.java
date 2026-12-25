package dev.whatsupdoc.results;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The check "blog" goes down after two failures in a row. */
class ResultRecorderIntegrationTest extends IntegrationTest {

    private static final Outcome UP = Outcome.up(Duration.ofMillis(12));

    private static final Outcome DOWN = Outcome.down("HTTP 500");

    @Autowired
    private ResultRecorder recorder;

    @Autowired
    private ResultQueries queries;

    @Autowired
    private CheckCatalog catalog;

    @Test
    void oneFailureBelowTheThresholdKeepsTheCheckUpAndSendsNothing() {
        // given
        recorder.record(blog(), UP);

        // when
        recorder.record(blog(), DOWN);

        // then
        assertThat(state()).extracting(CheckState::status).isEqualTo(CheckStatus.UP);
        assertThat(state()).extracting(CheckState::message).isNull();
        assertThat(alerts()).isEmpty();
    }

    @Test
    void reachingTheThresholdTurnsTheCheckDownAndAlertsOnce() {
        // given
        recorder.record(blog(), UP);
        recorder.record(blog(), DOWN);

        // when
        recorder.record(blog(), DOWN);
        recorder.record(blog(), DOWN);

        // then
        assertThat(state()).extracting(CheckState::status).isEqualTo(CheckStatus.DOWN);
        assertThat(alerts()).containsExactly("✖ awaria: Blog");
    }

    @Test
    void recoveryAfterAnOutageIsAnnounced() {
        // given
        recorder.record(blog(), DOWN);
        recorder.record(blog(), DOWN);
        clock.advance(Duration.ofMinutes(5));

        // when
        recorder.record(blog(), UP);

        // then
        assertThat(alerts()).containsExactly("✖ awaria: Blog", "● działa: Blog");
        Instant recovered = clock.instant();
        assertThat(state()).extracting(CheckState::since).isEqualTo(recovered);
    }

    @Test
    void everyResultCountsInTheDayOfTheConfiguredZone() {
        // when
        recorder.record(blog(), UP);
        recorder.record(blog(), DOWN);

        // then
        Instant midnight = Instant.parse("2026-06-09T22:00:00Z");
        List<ResultSummary> days = queries.summariesSince(Granularity.DAY, midnight);
        assertThat(days)
                .extracting(ResultSummary::upCount, ResultSummary::downCount)
                .containsExactly(tuple(1, 1));
        CheckKey blog = CheckKey.local("blog");
        assertThat(queries.latest(blog)).hasSize(2);
    }

    @Test
    void aMessageLongerThanItsColumnIsCutInsteadOfLosingTheResult() {
        // given
        String endless = "8000, ".repeat(Outcome.MAX_MESSAGE);
        Outcome failure = Outcome.down(endless);

        // when
        recorder.record(blog(), failure);
        recorder.record(blog(), failure);

        // then
        assertThat(state()).extracting(CheckState::status).isEqualTo(CheckStatus.DOWN);
        String message = state().message();
        assertThat(message).hasSize(Outcome.MAX_MESSAGE).endsWith("…");
    }

    private LocalCheck blog() {
        return catalog.find("blog").orElseThrow();
    }

    private CheckState state() {
        return queries.state(CheckKey.local("blog")).orElseThrow();
    }

    private List<@Nullable String> alerts() {
        return jdbc.queryForList("SELECT title FROM notification ORDER BY created_at", String.class);
    }
}
