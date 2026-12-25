package dev.whatsupdoc.results;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** A break ordered over the API; without an end it lasts until it is resumed. */
record Pause(
        @Id String id,
        @Nullable Instant endsAt,
        @Version @Nullable Long version) {

    boolean holds(Instant now) {
        return endsAt == null || now.isBefore(endsAt);
    }
}
