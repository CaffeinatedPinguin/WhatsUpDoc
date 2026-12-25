package dev.whatsupdoc.results;

import static org.assertj.core.api.Assertions.assertThat;

import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PlannedWorkFollowUpTest extends IntegrationTest {

    @Autowired
    private PlannedWorkFollowUp followUp;

    @Autowired
    private PlannedWork work;

    @Autowired
    private ResultRecorder recorder;

    @Autowired
    private CheckCatalog catalog;

    @Test
    void aFailureDuringAPauseIsReportedOnceWhenItEnds() {
        // given
        work.pause("backup", null);
        LocalCheck backup = catalog.find("backup").orElseThrow();
        recorder.record(backup, Outcome.down("disk full"));
        followUp.announce();
        List<?> whilePaused = jdbc.queryForList("SELECT title FROM notification");

        // when
        work.resume("backup");
        followUp.announce();
        followUp.announce();

        // then
        assertThat(whilePaused).isEmpty();
        var alerts = jdbc.queryForList("SELECT title FROM notification", String.class);
        assertThat(alerts).containsExactly("✖ awaria: Backup");
    }
}
