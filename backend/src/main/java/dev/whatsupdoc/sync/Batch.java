package dev.whatsupdoc.sync;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.settings.CheckKind;
import dev.whatsupdoc.settings.LocalCheck;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What one instance sends to another: all of its checks as they are, and results not yet confirmed. */
public record Batch(
        @NotNull @Size(max = LocalCheck.MAX_CHECKS) List<@NotNull @Valid Check> checks,
        @NotNull @Size(max = Batch.MAX_RESULTS) List<@NotNull @Valid Result> results) {

    public static final int MAX_RESULTS = 1000;

    private static final String ID = "[a-z0-9-]{1,64}";

    public record Check(
            @NotNull @Pattern(regexp = ID) String id,
            @NotNull CheckKind kind,
            @NotBlank @Size(max = LocalCheck.MAX_NAME) String name,
            @NotNull @Size(max = LocalCheck.MAX_NAME) String group,
            @NotNull @Size(max = LocalCheck.MAX_TARGET) String target,
            @NotNull CheckStatus status,
            @Nullable Instant since,
            @Nullable Instant checkedAt,
            @Nullable Long durationMs,
            @Nullable @Size(max = Outcome.MAX_MESSAGE) String message) {}

    public record Result(
            @NotNull UUID id,
            @NotNull @Pattern(regexp = ID) String checkId,
            @NotNull Instant observedAt,
            @NotNull CheckStatus status,
            @Nullable Long durationMs,
            @Nullable @Size(max = Outcome.MAX_MESSAGE) String message,
            boolean maintenance) {}
}
