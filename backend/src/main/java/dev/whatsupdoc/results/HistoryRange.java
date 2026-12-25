package dev.whatsupdoc.results;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.IntStream;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** A period the status page can show, cut into the bars it draws. */
@RequiredArgsConstructor
public enum HistoryRange {
    DAY(Granularity.HOUR, 24, 1),
    WEEK(Granularity.HOUR, 28, 6),
    MONTH(Granularity.DAY, 30, 1),
    QUARTER(Granularity.DAY, 30, 3),
    YEAR(Granularity.DAY, 52, 7);

    @Getter
    private final Granularity granularity;

    private final int bars;
    private final int unitsPerBar;

    /** The start of every bar, oldest first; the last one holds the present. */
    public List<Instant> barStarts(Instant now, ZoneId zone) {
        ZonedDateTime current = granularity.startOf(now, zone);
        return IntStream.rangeClosed(1, bars)
                .mapToLong(bar -> (long) (bars - bar + 1) * unitsPerBar - 1)
                .mapToObj(units -> granularity.before(current, units))
                .toList();
    }
}
