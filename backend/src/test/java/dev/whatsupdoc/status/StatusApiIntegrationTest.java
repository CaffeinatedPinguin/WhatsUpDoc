package dev.whatsupdoc.status;

import static org.assertj.core.api.Assertions.assertThat;

import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.results.ResultRecorder;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class StatusApiIntegrationTest extends IntegrationTest {

    /** The frontend tests read the same file, so both sides agree on the shape. */
    private static final Path EXAMPLE = Path.of("../api/status.example.json");

    private static final String OFFICE_BATCH = """
            {"checks":[{"id":"router","kind":"PORTS","name":"Router","group":"Biuro",
              "target":"10.0.0.1 (porty 443)","status":"UP","since":"2026-06-10T00:00:00Z",
              "checkedAt":"2026-06-10T00:00:00Z","durationMs":3}],
             "results":[{"id":"0b8d9f4e-2f0f-4b9e-8a0e-0f6a3c1c9b11","checkId":"router",
              "observedAt":"2026-06-10T00:00:00Z","status":"UP","durationMs":3,"maintenance":false}]}
            """;

    private static final Outcome UP = Outcome.up(Duration.ofMillis(184));

    @Autowired
    private ResultRecorder recorder;

    @Autowired
    private CheckCatalog catalog;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void theStatusPageMatchesTheSharedExample() {
        // given
        record("blog", UP);
        record("nas", Outcome.down("Zamknięte porty: 1"));
        api().post()
                .uri("/api/ingest")
                .headers(headers -> headers.setBearerAuth("office-secret"))
                .contentType(MediaType.APPLICATION_JSON)
                .body(OFFICE_BATCH)
                .retrieve()
                .toBodilessEntity();

        // when
        String body = api().get().uri("/api/status").retrieve().body(String.class);

        // then
        JsonNode actual = json.readTree(body);
        JsonNode expected = json.readTree(EXAMPLE.toFile());
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void theDetailsOfACheckListItsResults() {
        // given
        record("blog", UP);

        // when
        String body = api().get().uri("/api/checks/local/blog").retrieve().body(String.class);

        // then
        JsonNode details = json.readTree(body);
        assertThat(details.get("results")).hasSize(1);
        assertThat(details.get("runs")).isEmpty();
    }

    @Test
    void anUnknownCheckIsNotFound() {
        // when
        HttpStatusCode status = get("/api/checks/local/ghost");

        // then
        assertThat(status).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void theHealthEndpointIsOpenAndOtherPathsAreClosed() {
        // when
        HttpStatusCode health = get("/healthz");
        HttpStatusCode other = get("/env");

        // then
        assertThat(health).isEqualTo(HttpStatus.OK);
        assertThat(other).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private void record(String id, Outcome outcome) {
        LocalCheck check = catalog.find(id).orElseThrow();
        recorder.record(check, outcome);
    }

    private HttpStatusCode get(String path) {
        return api().get().uri(path).retrieve().toBodilessEntity().getStatusCode();
    }
}
