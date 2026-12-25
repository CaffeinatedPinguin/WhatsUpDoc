package dev.whatsupdoc.results;

import static org.assertj.core.api.Assertions.assertThat;

import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class PauseIntegrationTest extends IntegrationTest {

    private static final Outcome DOWN = Outcome.down("Zamknięte porty: 1");

    @Autowired
    private ResultRecorder recorder;

    @Autowired
    private CheckCatalog catalog;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void aPausedCheckIsShownAsPlannedWorkAndRaisesNoAlert() {
        // when
        HttpStatusCode paused = order(HttpMethod.PUT, "/api/pause/nas");
        record("nas", DOWN);

        // then
        assertThat(paused).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(shownStatus("nas")).isEqualTo("MAINTENANCE");
        assertThat(shownStatus("blog")).isEqualTo("UNKNOWN");
        assertThat(jdbc.queryForList("SELECT title FROM notification")).isEmpty();
    }

    @Test
    void aResumedCheckShowsItsStateAgain() {
        // given
        order(HttpMethod.PUT, "/api/pause/nas");
        record("nas", DOWN);

        // when
        order(HttpMethod.DELETE, "/api/pause/nas");

        // then
        assertThat(shownStatus("nas")).isEqualTo("DOWN");
    }

    @Test
    void aPauseOfEverythingEndsByItselfAfterItsTime() {
        // given
        order(HttpMethod.PUT, "/api/pause?for=2h");
        String during = shownStatus("blog");

        // when
        clock.advance(Duration.ofHours(2));

        // then
        assertThat(during).isEqualTo("MAINTENANCE");
        assertThat(shownStatus("blog")).isEqualTo("UNKNOWN");
    }

    @Test
    void resumingEverythingEndsAlsoThePausesOfSingleChecks() {
        // given
        order(HttpMethod.PUT, "/api/pause");
        order(HttpMethod.PUT, "/api/pause/nas");

        // when
        order(HttpMethod.DELETE, "/api/pause");

        // then
        assertThat(shownStatus("nas")).isEqualTo("UNKNOWN");
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            /api/pause/ghost,      404
            /api/pause/nas?for=0s, 400
            """)
    void aWrongOrderIsRefused(String path, int status) {
        // when
        HttpStatusCode answer = order(HttpMethod.PUT, path);

        // then
        assertThat(answer.value()).isEqualTo(status);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            ,                 401
            wrong,            401
            heartbeat-secret, 403
            """)
    void onlyThePauseTokenMayPause(String token, int status) {
        // when
        HttpStatusCode answer = send(HttpMethod.PUT, "/api/pause", token);

        // then
        assertThat(answer.value()).isEqualTo(status);
    }

    private HttpStatusCode order(HttpMethod method, String path) {
        return send(method, path, "pause-secret");
    }

    private HttpStatusCode send(HttpMethod method, String path, String token) {
        return api().method(method)
                .uri(path)
                .headers(headers -> {
                    if (token != null) {
                        headers.setBearerAuth(token);
                    }
                })
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();
    }

    private void record(String id, Outcome outcome) {
        LocalCheck check = catalog.find(id).orElseThrow();
        recorder.record(check, outcome);
    }

    private String shownStatus(String id) {
        String body = api().get().uri("/api/status").retrieve().body(String.class);
        return json.readTree(body)
                .get("checks")
                .valueStream()
                .filter(check -> hasId(check, id))
                .map(check -> check.get("status"))
                .map(JsonNode::asString)
                .findFirst()
                .orElseThrow();
    }

    private static boolean hasId(JsonNode check, String id) {
        String own = check.get("id").asString();
        return id.equals(own);
    }
}
