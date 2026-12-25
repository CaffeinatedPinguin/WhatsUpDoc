package dev.whatsupdoc.testsupport;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * One PostgreSQL and one application context for all integration tests, with background work switched off.
 * Every test starts with empty tables and the clock at {@link TestClock#START}.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"WHATSUPDOC_CONFIG=classpath:whatsupdoc-test.yaml", "scheduling.enabled=false"})
@Import(IntegrationTest.ClockOverride.class)
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected TestClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @LocalServerPort
    protected int port;

    @BeforeEach
    void cleanUp() {
        jdbc.execute("""
                TRUNCATE check_state, check_result, result_summary, pause, heartbeat_run, alert_state, notification,
                    remote_check, source_seen
                """);
        clock.set(TestClock.START);
    }

    /** A client of the running application that hands back every status instead of throwing. */
    protected RestClient api() {
        return RestClient.builder()
                .requestFactory(new JdkClientHttpRequestFactory())
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockOverride {

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }
}
