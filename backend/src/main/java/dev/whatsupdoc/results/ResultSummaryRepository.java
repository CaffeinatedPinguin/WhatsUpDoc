package dev.whatsupdoc.results;

import java.time.Instant;
import java.util.List;
import org.springframework.data.repository.ListCrudRepository;

interface ResultSummaryRepository extends ListCrudRepository<ResultSummary, String> {

    List<ResultSummary> findByGranularityAndBucketStartGreaterThanEqual(Granularity granularity, Instant from);

    void deleteByGranularityAndBucketStartBefore(Granularity granularity, Instant limit);
}
