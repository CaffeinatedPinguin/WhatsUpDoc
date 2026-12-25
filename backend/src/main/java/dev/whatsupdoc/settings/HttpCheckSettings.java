package dev.whatsupdoc.settings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.Duration;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.bind.DefaultValue;

public record HttpCheckSettings(
        @NotBlank @Size(max = LocalCheck.MAX_NAME) String name,

        @DefaultValue("Inne") @Size(max = LocalCheck.MAX_NAME)
        String group,

        @NotNull URI url,
        @DefaultValue("60s") Duration every,
        @DefaultValue("10s") Duration timeout,
        @Size(min = 1) @Nullable Set<@Min(100) @Max(599) Integer> expectedStatus,
        @Size(min = 1) @Nullable Set<@Min(100) @Max(599) Integer> unexpectedStatus,
        @DefaultValue("1") @Min(1) int failureThreshold,
        @DefaultValue("14d") Duration certificateWarning) {

    public HttpCheckSettings {
        String scheme = url.getScheme();
        boolean web = "http".equals(scheme) || "https".equals(scheme);
        SettingsRules.require(web && url.getHost() != null, name + ": url must be a full http or https address");
        boolean timely = timeout.toMillis() > 0 && timeout.compareTo(every) < 0;
        SettingsRules.require(timely, name + ": timeout must be at least 1ms and shorter than every");
        boolean warns = !certificateWarning.isNegative();
        SettingsRules.require(warns, name + ": certificate-warning must not be negative");
        boolean oneRule = expectedStatus == null || unexpectedStatus == null;
        SettingsRules.require(oneRule, name + ": set expected-status or unexpected-status, not both");
        if (expectedStatus == null && unexpectedStatus == null) {
            expectedStatus = Set.of(200);
        }
    }

    /** Whether an answer with this status counts as working. */
    public boolean accepts(int status) {
        return expectedStatus != null
                ? expectedStatus.contains(status)
                : unexpectedStatus == null || !unexpectedStatus.contains(status);
    }
}
