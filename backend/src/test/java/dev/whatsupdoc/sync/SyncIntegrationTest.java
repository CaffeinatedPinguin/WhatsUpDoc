package dev.whatsupdoc.sync;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.results.ResultQueries;
import dev.whatsupdoc.results.ResultRecorder;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.settings.PushSettings;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;

/** The application sends its own checks to itself as the source "office". */
class SyncIntegrationTest extends IntegrationTest {

    private static final String BATCH = """
            {"checks":[{"id":"router","kind":"PORTS","name":"Router","group":"Biuro","target":"10.0.0.1",
              "status":"UP"}],
             "results":[{"id":"0b8d9f4e-2f0f-4b9e-8a0e-0f6a3c1c9b11","checkId":"router",
              "observedAt":"2026-06-10T00:00:00Z","status":"UP","maintenance":false}]}
            """;

    @Autowired
    private PushSender sender;

    @Autowired
    private ResultRecorder recorder;

    @Autowired
    private ResultQueries queries;

    @Autowired
    private CheckCatalog catalog;

    @Autowired
    private SourceWatch watch;

    @Test
    void theSenderDeliversStatesAndResultsAndMarksThemSent() {
        // given
        recordOwnResult();

        // when
        sender.push(settings("office-secret"));

        // then
        assertThat(queries.unpushed()).isEmpty();
        var received = jdbc.queryForList("SELECT id FROM check_state ORDER BY id", String.class);
        assertThat(received).contains("local/blog", "office/blog", "office/nas", "office/backup");
    }

    @Test
    void anUnconfirmedResultWaitsForTheNextAttempt() {
        // given
        recordOwnResult();

        // when
        sender.push(settings("wrong-token"));

        // then
        assertThat(queries.unpushed()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 302})
    void anAnswerThatIsNotTheReceiversConfirmationKeepsTheResults(int status) throws IOException {
        // given
        recordOwnResult();
        HttpServer proxy = answering(status);
        int proxyPort = proxy.getAddress().getPort();
        URI url = URI.create("http://localhost:" + proxyPort);

        // when
        sender.push(new PushSettings(url, "office-secret", Duration.ofMinutes(1)));
        proxy.stop(0);

        // then
        assertThat(queries.unpushed()).hasSize(1);
    }

    @Test
    void aBacklogLargerThanOneBatchGoesOutAtOnce() {
        // given
        jdbc.execute("""
                INSERT INTO check_result (id, source, check_id, observed_at, status, maintenance, pushed)
                SELECT gen_random_uuid(), 'local', 'blog', timestamptz '2026-06-09' + n * interval '1 second',
                       'UP', false, false
                FROM generate_series(1, 1200) AS n
                """);

        // when
        sender.push(settings("office-secret"));

        // then
        assertThat(queries.unpushed()).isEmpty();
    }

    @Test
    void aRepeatedBatchIsStoredOnce() {
        // given
        assertThat(send(BATCH, "office-secret")).isEqualTo(HttpStatus.NO_CONTENT);

        // when
        send(BATCH, "office-secret");

        // then
        Integer results = jdbc.queryForObject("SELECT count(*) FROM check_result", Integer.class);
        Integer counted =
                jdbc.queryForObject("SELECT up_count FROM result_summary WHERE granularity = 'DAY'", Integer.class);
        assertThat(results).isOne();
        assertThat(counted).isOne();
    }

    @Test
    void aCheckMissingFromTheBatchDisappears() {
        // given
        send(BATCH, "office-secret");

        // when
        send("{\"checks\":[],\"results\":[]}", "office-secret");

        // then
        Integer checks = jdbc.queryForObject("SELECT count(*) FROM remote_check", Integer.class);
        assertThat(checks).isZero();
    }

    @Test
    void onlyASourceTokenMayDeliver() {
        // when
        HttpStatusCode heartbeatToken = send(BATCH, "heartbeat-secret");

        // then
        assertThat(heartbeatToken).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void anInvalidBatchIsRejected() {
        // when
        HttpStatusCode status = send("{\"checks\":[{\"id\":\"A B\"}],\"results\":[]}", "office-secret");

        // then
        assertThat(status).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void aSourceThatGoesSilentIsAnnouncedAndItsReturnToo() {
        // given
        watch.check();
        send(BATCH, "office-secret");
        watch.check();
        clock.advance(Duration.ofMinutes(6));

        // when
        watch.check();
        send(BATCH, "office-secret");
        watch.check();

        // then
        var alerts = jdbc.queryForList("SELECT title FROM notification ORDER BY created_at", String.class);
        assertThat(alerts).containsExactly("✖ awaria: Źródło Biuro", "● działa: Źródło Biuro");
    }

    private static HttpServer answering(int status) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().add("Location", "/login");
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        return server;
    }

    private void recordOwnResult() {
        LocalCheck blog = catalog.find("blog").orElseThrow();
        Outcome up = Outcome.up(Duration.ofMillis(7));
        recorder.record(blog, up);
    }

    private PushSettings settings(String token) {
        URI self = URI.create("http://localhost:" + port);
        return new PushSettings(self, token, Duration.ofMinutes(1));
    }

    private HttpStatusCode send(String batch, String token) {
        return api().post()
                .uri("/api/ingest")
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(batch)
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();
    }
}
