package dev.whatsupdoc.results;

import org.springframework.data.repository.ListCrudRepository;

interface CheckStateRepository extends ListCrudRepository<CheckState, String> {}
