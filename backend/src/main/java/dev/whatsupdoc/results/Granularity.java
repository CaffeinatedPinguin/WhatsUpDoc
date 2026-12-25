package dev.whatsupdoc.results;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;

/** How finely results are counted; hours and days are those of the configured time zone. */
@RequiredArgsConstructor
public enum Granularity {
    HOUR(ChronoUnit.HOURS),
    DAY(ChronoUnit.DAYS);

    private final ChronoUnit unit;

    ZonedDateTime startOf(Instant at, ZoneId zone) {
        return at.atZone(zone).truncatedTo(unit);
    }

    Instant before(ZonedDateTime start, long units) {
        return start.minus(units, unit).toInstant();
    }
}
