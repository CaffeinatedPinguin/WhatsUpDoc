package dev.whatsupdoc.heartbeats;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

interface HeartbeatRunRepository extends ListCrudRepository<HeartbeatRun, UUID> {

    /** The run that is going on; a new start closes the one before, so there is at most one. */
    Optional<HeartbeatRun> findFirstByCheckIdAndReceivedAtIsNotNullAndOutcomeIsNull(String checkId);

    Optional<HeartbeatRun> findFirstByCheckIdAndReceivedAtIsNotNullOrderByReceivedAtDesc(String checkId);

    /** The last deadline that was judged. */
    Optional<HeartbeatRun> findFirstByCheckIdAndDueAtIsNotNullOrderByDueAtDesc(String checkId);

    List<HeartbeatRun> findByCheckIdAndDueAtIsNullAndReceivedAtBetween(String checkId, Instant from, Instant to);

    List<HeartbeatRun> findByCheckIdAndDueAtIsNullAndFinishedAtBetween(String checkId, Instant from, Instant to);

    boolean existsByCheckId(String checkId);

    List<HeartbeatRun> findTop50ByCheckIdOrderByCreatedAtDesc(String checkId);

    void deleteByCreatedAtBefore(Instant limit);

    void deleteByCreatedAtBeforeAndIdNotIn(Instant limit, List<UUID> kept);
}
