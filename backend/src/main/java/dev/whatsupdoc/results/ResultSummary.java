package dev.whatsupdoc.results;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** Counts of one check in one hour or day, so the status page does not read every single result. */
public record ResultSummary(
        @Id String id,
        String source,
        String checkId,
        Granularity granularity,
        Instant bucketStart,
        int upCount,
        int warnCount,
        int downCount,
        @Version @Nullable Long version) {

    static ResultSummary empty(CheckKey key, Granularity granularity, Instant start) {
        String id = key.id() + "/" + granularity + "/" + start;
        return new ResultSummary(id, key.source(), key.checkId(), granularity, start, 0, 0, 0, null);
    }

    ResultSummary add(CheckStatus status) {
        int up = upCount + (status == CheckStatus.UP ? 1 : 0);
        int warn = warnCount + (status == CheckStatus.WARN ? 1 : 0);
        int down = downCount + (status == CheckStatus.DOWN ? 1 : 0);
        return new ResultSummary(id, source, checkId, granularity, bucketStart, up, warn, down, version);
    }

    public int total() {
        return upCount + warnCount + downCount;
    }
}
