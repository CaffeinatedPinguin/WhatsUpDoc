package dev.whatsupdoc.sync;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** When a source sent its last batch. */
public record SourceSeen(
        @Id String id, Instant seenAt, @Version @Nullable Long version) {}
