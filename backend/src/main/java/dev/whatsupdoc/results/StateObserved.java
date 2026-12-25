package dev.whatsupdoc.results;

import org.jspecify.annotations.Nullable;

/** Published inside the writing transaction after the state of something worth an alert was computed. */
public record StateObserved(
        CheckKey key,
        String name,
        CheckStatus status,
        @Nullable String message,
        boolean maintenance) {}
