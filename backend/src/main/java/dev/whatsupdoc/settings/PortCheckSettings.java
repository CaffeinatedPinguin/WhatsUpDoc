package dev.whatsupdoc.settings;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Ports are single numbers or ranges such as {@code 8000-8010}. */
public record PortCheckSettings(
        @NotBlank @Size(max = LocalCheck.MAX_NAME) String name,

        @DefaultValue("Inne") @Size(max = LocalCheck.MAX_NAME)
        String group,

        @NotBlank String host,
        @NotEmpty List<String> ports,
        @DefaultValue("open") PortExpectation expect,
        @DefaultValue("5m") Duration every,
        @DefaultValue("3s") Duration timeout,
        @DefaultValue("1") @Min(1) int failureThreshold) {

    public PortCheckSettings {
        PortRanges.parse(ports);
        boolean timely = timeout.toMillis() > 0 && timeout.compareTo(every) < 0;
        SettingsRules.require(timely, name + ": timeout must be at least 1ms and shorter than every");
    }

    public List<Integer> portNumbers() {
        return PortRanges.parse(ports);
    }
}
