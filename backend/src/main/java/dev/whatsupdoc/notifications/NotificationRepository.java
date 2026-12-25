package dev.whatsupdoc.notifications;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

interface NotificationRepository extends ListCrudRepository<Notification, UUID> {

    List<Notification> findByStateOrderByCreatedAt(Notification.State state);

    void deleteByCreatedAtBeforeAndStateNot(Instant limit, Notification.State state);
}
