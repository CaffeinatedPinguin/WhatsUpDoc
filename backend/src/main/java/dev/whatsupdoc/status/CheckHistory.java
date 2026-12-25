package dev.whatsupdoc.status;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.ResultSummary;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The bars and the availability of one check over the shown period. */
record CheckHistory(List<CheckStatus> bars, @Nullable Double availability) {

    /** A bar shows the worst that happened in its time. */
    private static final List<CheckStatus> FROM_BEST =
            List.of(CheckStatus.UNKNOWN, CheckStatus.UP, CheckStatus.WARN, CheckStatus.DOWN);

    static CheckHistory of(List<ResultSummary> summaries, List<Instant> barStarts) {
        int count = barStarts.size();
        List<CheckStatus> bars = new ArrayList<>(Collections.nCopies(count, CheckStatus.UNKNOWN));
        for (ResultSummary summary : summaries) {
            int bar = barOf(summary.bucketStart(), barStarts);
            CheckStatus worse = worse(bars.get(bar), statusOf(summary));
            bars.set(bar, worse);
        }
        return new CheckHistory(bars, availability(summaries));
    }

    /** The last bar that started before the time; a sender with a fast clock lands in the newest. */
    private static int barOf(Instant time, List<Instant> barStarts) {
        int found = Collections.binarySearch(barStarts, time);
        return found >= 0 ? found : -found - 2;
    }

    /** The share of results that were not down. */
    private static @Nullable Double availability(List<ResultSummary> summaries) {
        long total = summaries.stream().mapToLong(ResultSummary::total).sum();
        if (total == 0) {
            return null;
        }
        long down = summaries.stream().mapToLong(ResultSummary::downCount).sum();
        return (double) (total - down) / total;
    }

    private static CheckStatus worse(CheckStatus one, CheckStatus other) {
        return FROM_BEST.indexOf(one) > FROM_BEST.indexOf(other) ? one : other;
    }

    private static CheckStatus statusOf(ResultSummary summary) {
        if (summary.downCount() > 0) {
            return CheckStatus.DOWN;
        }
        return summary.warnCount() > 0 ? CheckStatus.WARN : CheckStatus.UP;
    }
}
