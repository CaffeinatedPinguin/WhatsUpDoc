package dev.whatsupdoc.results;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

interface CheckResultRepository extends ListCrudRepository<CheckResult, UUID> {

    List<CheckResult> findTop100BySourceAndCheckIdOrderByObservedAtDesc(String source, String checkId);

    List<CheckResult> findTop1000BySourceAndPushedFalseOrderByObservedAt(String source);

    void deleteByObservedAtBefore(Instant limit);
}
