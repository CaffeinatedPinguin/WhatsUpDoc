package dev.whatsupdoc.notifications;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

interface NotificationRepository extends ListCrudRepository<Notification, UUID> {

    List<Notification> findTop20ByStateAndNextAttemptAtLessThanEqualOrderByCreatedAt(
            Notification.State state, Instant now);

    void deleteByCreatedAtBeforeAndStateNot(Instant limit, Notification.State state);
}
