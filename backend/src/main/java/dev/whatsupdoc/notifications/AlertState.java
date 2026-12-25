package dev.whatsupdoc.notifications;

import dev.whatsupdoc.results.CheckStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** The state the last alert (or the last quiet start) was about. */
public record AlertState(
        @Id String id,
        CheckStatus status,
        @Version @Nullable Long version) {}
