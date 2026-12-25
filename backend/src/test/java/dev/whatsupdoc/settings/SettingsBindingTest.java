package dev.whatsupdoc.settings;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** A broken configuration file has to stop the start with a message naming the problem. */
class SettingsBindingTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner().withUserConfiguration(Properties.class);

    @Test
    void aValidConfigurationStarts() {
        runner.withPropertyValues(
                        "whatsupdoc.zone=Europe/Warsaw",
                        "whatsupdoc.http.blog.name=Blog",
                        "whatsupdoc.http.blog.url=https://example.org",
                        "whatsupdoc.maintenance.night.checks=blog",
                        "whatsupdoc.maintenance.night.from=2026-01-01T01:00:00",
                        "whatsupdoc.maintenance.night.to=2026-01-01T02:00:00")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void aMisspelledFieldIsRejected() {
        runner.withPropertyValues(
                        "whatsupdoc.http.blog.name=Blog",
                        "whatsupdoc.http.blog.url=https://example.org",
                        "whatsupdoc.http.blog.evry=5s")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("evry"));
    }

    @Test
    void anUnsetEnvironmentVariableIsNotAToken() {
        runner.withPropertyValues(
                        "whatsupdoc.heartbeat-token=${MISSING_TOKEN}",
                        "whatsupdoc.heartbeats.job.name=Job",
                        "whatsupdoc.heartbeats.job.cron=0 0 3 * * *")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("heartbeat-token"));
    }

    @Test
    void heartbeatsNeedAToken() {
        runner.withPropertyValues("whatsupdoc.heartbeats.job.name=Job", "whatsupdoc.heartbeats.job.cron=0 0 3 * * *")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("heartbeat-token"));
    }

    @Test
    void theSameIdInTwoSectionsIsRejected() {
        runner.withPropertyValues(
                        "whatsupdoc.http.nas.name=NAS",
                        "whatsupdoc.http.nas.url=http://nas",
                        "whatsupdoc.ports.nas.name=NAS",
                        "whatsupdoc.ports.nas.host=nas",
                        "whatsupdoc.ports.nas.ports=22")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("used twice"));
    }

    @Test
    void aTimeoutLongerThanTheIntervalIsRejected() {
        runner.withPropertyValues(
                        "whatsupdoc.http.blog.name=Blog",
                        "whatsupdoc.http.blog.url=https://example.org",
                        "whatsupdoc.http.blog.every=5s")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("shorter than every"));
    }

    @Test
    void maintenanceOfAnUnknownCheckIsRejected() {
        runner.withPropertyValues(
                        "whatsupdoc.maintenance.night.checks=ghost",
                        "whatsupdoc.maintenance.night.cron=0 0 4 * * *",
                        "whatsupdoc.maintenance.night.duration=1h")
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining("ghost"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                    whatsupdoc.retention.results=-1s                                                | retention
                    whatsupdoc.retention.summaries=0s                                               | retention
                    whatsupdoc.http.blog.timeout=-1s                                                | timeout
                    whatsupdoc.http.blog.timeout=500us                                              | timeout
                    whatsupdoc.http.blog.expected-status=                                           | expectedStatus
                    whatsupdoc.http.blog.unexpected-status=                                         | unexpectedStatus
                    whatsupdoc.http.blog.expected-status=201;whatsupdoc.http.blog.unexpected-status=200 | not both
                    whatsupdoc.heartbeats.job.grace=-1m                                             | grace
                    whatsupdoc.heartbeats.job.max-duration=0s                                       | max-duration
                    whatsupdoc.heartbeats.job.cron=0 0 0 30 2 *                                     | invalid cron
                    whatsupdoc.sources.a.token=t;whatsupdoc.sources.a.stale-after=0s                | stale-after
                    whatsupdoc.push.url=http://hub;whatsupdoc.push.token=t;whatsupdoc.push.every=0s | every
                    whatsupdoc.maintenance.m.checks=blog;whatsupdoc.maintenance.m.from=2026-01-01T02:00:00;whatsupdoc.maintenance.m.to=2026-01-01T01:00:00 | after 'from'
                    whatsupdoc.maintenance.m.checks=blog;whatsupdoc.maintenance.m.cron=0 0 4 * * *;whatsupdoc.maintenance.m.duration=0s | duration must be positive
                    whatsupdoc.notifications.aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.type=pushover;whatsupdoc.notifications.aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.token=t;whatsupdoc.notifications.aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.user=u | not a valid id
                    """)
    void anImpossibleValueIsRejected(String properties, String problem) {
        runner.withPropertyValues(
                        "whatsupdoc.heartbeat-token=token",
                        "whatsupdoc.http.blog.name=Blog",
                        "whatsupdoc.http.blog.url=https://example.org",
                        "whatsupdoc.heartbeats.job.name=Job",
                        "whatsupdoc.heartbeats.job.cron=0 0 3 * * *")
                .withPropertyValues(properties.split(";"))
                .run(context -> assertThat(context).getFailure().hasStackTraceContaining(problem));
    }

    @Test
    void aNameLongerThanAReceiverAcceptsIsRejected() {
        // given
        String name = "x".repeat(LocalCheck.MAX_NAME + 1);

        // when
        ApplicationContextRunner configured = runner.withPropertyValues(
                "whatsupdoc.http.blog.name=" + name, "whatsupdoc.http.blog.url=https://example.org");

        // then
        configured.run(context -> assertThat(context).getFailure().hasStackTraceContaining("http[blog].name"));
    }

    @Test
    void aTargetIsCutToWhatAReceiverAccepts() {
        // given
        String target = "x".repeat(LocalCheck.MAX_TARGET + 1);

        // when
        LocalCheck check = new LocalCheck("nas", CheckKind.PORTS, "NAS", "Dom", target, 1);

        // then
        assertThat(check.target()).hasSize(LocalCheck.MAX_TARGET);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(WhatsUpDocProperties.class)
    static class Properties {}
}
