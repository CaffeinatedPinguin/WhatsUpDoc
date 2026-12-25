package dev.whatsupdoc.notifications;

import org.springframework.data.repository.ListCrudRepository;

interface AlertStateRepository extends ListCrudRepository<AlertState, String> {}
