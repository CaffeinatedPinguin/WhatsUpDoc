package dev.whatsupdoc.sync;

import java.util.List;
import org.springframework.data.repository.ListCrudRepository;

interface RemoteCheckRepository extends ListCrudRepository<RemoteCheck, String> {

    List<RemoteCheck> findBySourceOrderById(String source);
}
