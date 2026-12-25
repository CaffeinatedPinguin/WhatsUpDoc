package dev.whatsupdoc.results;

import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.stereotype.Component;

/** Stores results and counts them per hour and per day of the configured time zone. */
@Component
@RequiredArgsConstructor
class History {

    private final CheckResultRepository results;
    private final ResultSummaryRepository summaries;
    private final JdbcAggregateTemplate aggregates;
    private final WhatsUpDocProperties properties;

    /** Adds a result once; a repeated delivery of the same id changes nothing. */
    void add(CheckResult result) {
        if (results.existsById(result.id())) {
            return;
        }
        aggregates.insert(result);
        if (!result.maintenance()) {
            for (Granularity granularity : Granularity.values()) {
                count(result, granularity);
            }
        }
    }

    private void count(CheckResult result, Granularity granularity) {
        CheckKey key = new CheckKey(result.source(), result.checkId());
        Instant start =
                granularity.startOf(result.observedAt(), properties.zone()).toInstant();
        ResultSummary empty = ResultSummary.empty(key, granularity, start);
        ResultSummary summary = summaries.findById(empty.id()).orElse(empty);
        ResultSummary counted = summary.add(result.status());
        summaries.save(counted);
    }

    void removeOlderThan(Instant resultLimit, Instant hourLimit, Instant dayLimit) {
        results.deleteByObservedAtBefore(resultLimit);
        summaries.deleteByGranularityAndBucketStartBefore(Granularity.HOUR, hourLimit);
        summaries.deleteByGranularityAndBucketStartBefore(Granularity.DAY, dayLimit);
    }
}
