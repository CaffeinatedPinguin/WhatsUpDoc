package dev.whatsupdoc.settings;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

class MaintenanceCalendarTest {

    /** A Sunday window at 04:00 Warsaw time and one on 2026-06-12 from 10:00 to 11:00. */
    private final MaintenanceCalendar calendar = new MaintenanceCalendar(properties());

    @ParameterizedTest
    @CsvSource({
        "2026-06-14T01:59:59Z, false",
        "2026-06-14T02:00:00Z, true",
        "2026-06-14T02:59:00Z, true",
        "2026-06-14T03:00:00Z, false",
        // Winter time: 04:00 in Warsaw is 03:00 UTC.
        "2026-12-13T03:30:00Z, true",
        "2026-06-12T08:00:00Z, true",
        "2026-06-12T09:00:00Z, false"
    })
    void aWindowCoversItsLocalTime(Instant now, boolean expected) {
        // when
        boolean active = calendar.isActive("nas", now);

        // then
        assertThat(active).isEqualTo(expected);
    }

    @Test
    void anotherCheckIsNotCovered() {
        // given
        Instant insideTheWindow = Instant.parse("2026-06-14T02:30:00Z");

        // when
        boolean active = calendar.isActive("blog", insideTheWindow);

        // then
        assertThat(active).isFalse();
    }

    private static WhatsUpDocProperties properties() {
        var source = new MapConfigurationPropertySource();
        source.put("whatsupdoc.zone", "Europe/Warsaw");
        source.put("whatsupdoc.ports.nas.name", "NAS");
        source.put("whatsupdoc.ports.nas.host", "nas");
        source.put("whatsupdoc.ports.nas.ports", "22");
        source.put("whatsupdoc.maintenance.weekly.checks", "nas");
        source.put("whatsupdoc.maintenance.weekly.cron", "0 0 4 * * SUN");
        source.put("whatsupdoc.maintenance.weekly.duration", "1h");
        source.put("whatsupdoc.maintenance.once.checks", "nas");
        source.put("whatsupdoc.maintenance.once.from", "2026-06-12T10:00:00");
        source.put("whatsupdoc.maintenance.once.to", "2026-06-12T11:00:00");
        return new Binder(source).bindOrCreate("whatsupdoc", WhatsUpDocProperties.class);
    }
}
