package dev.whatsupdoc.results;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HistoryRangeTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");

    @ParameterizedTest
    @CsvSource(textBlock = """
            DAY,     24, 2026-06-09T13:00:00Z, 2026-06-10T12:00:00Z
            WEEK,    28, 2026-06-03T13:00:00Z, 2026-06-10T07:00:00Z
            MONTH,   30, 2026-05-11T22:00:00Z, 2026-06-09T22:00:00Z
            QUARTER, 30, 2026-03-12T23:00:00Z, 2026-06-07T22:00:00Z
            YEAR,    52, 2025-06-11T22:00:00Z, 2026-06-03T22:00:00Z
            """)
    void everyRangeHasItsBarsEndingWithThePresent(HistoryRange range, int bars, Instant first, Instant last) {
        // when
        List<Instant> starts = range.barStarts(Instant.parse("2026-06-10T12:30:00Z"), WARSAW);

        // then
        assertThat(starts).hasSize(bars).isSorted().doesNotHaveDuplicates();
        assertThat(starts.getFirst()).isEqualTo(first);
        assertThat(starts.getLast()).isEqualTo(last);
    }

    @Test
    void aDayStartsAtLocalMidnightAcrossTheClockChange() {
        // when
        List<Instant> starts = HistoryRange.MONTH.barStarts(Instant.parse("2026-03-30T12:00:00Z"), WARSAW);

        // then
        assertThat(starts).contains(Instant.parse("2026-03-28T23:00:00Z"), Instant.parse("2026-03-29T22:00:00Z"));
    }
}
