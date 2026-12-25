package dev.whatsupdoc.results;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Read access to states and history for the status page and for the delivery to another instance. */
@Component
@RequiredArgsConstructor
public class ResultQueries {

    private final CheckStateRepository states;

    private final CheckResultRepository results;

    private final ResultSummaryRepository summaries;

    private final Writes writes;

    public Map<String, CheckState> statesById() {
        return states.findAll().stream().collect(Collectors.toMap(CheckState::id, state -> state));
    }

    public Optional<CheckState> state(CheckKey key) {
        return states.findById(key.id());
    }

    public List<CheckResult> latest(CheckKey key) {
        return results.findTop100BySourceAndCheckIdOrderByObservedAtDesc(key.source(), key.checkId());
    }

    public List<ResultSummary> summariesSince(Granularity granularity, Instant from) {
        return summaries.findByGranularityAndBucketStartGreaterThanEqual(granularity, from);
    }

    /** The oldest results of own checks that the other instance has not confirmed. */
    public List<CheckResult> unpushed() {
        return results.findTop1000BySourceAndPushedFalseOrderByObservedAt(CheckKey.LOCAL);
    }

    public void markPushed(List<UUID> ids) {
        writes.run(() -> {
            List<CheckResult> delivered = results.findAllById(ids);
            List<CheckResult> marked =
                    delivered.stream().map(CheckResult::markPushed).toList();
            results.saveAll(marked);
        });
    }
}
