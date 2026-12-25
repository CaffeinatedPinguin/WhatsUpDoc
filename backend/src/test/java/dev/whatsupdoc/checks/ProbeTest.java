package dev.whatsupdoc.checks;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.settings.HttpCheckSettings;
import dev.whatsupdoc.settings.PortCheckSettings;
import dev.whatsupdoc.settings.PortExpectation;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

/** The probes against real sockets on this machine. */
class ProbeTest {

    private final HttpProbe http = new HttpProbe(new CertificateExpiry(Clock.systemUTC()));

    private final PortProbe ports = new PortProbe(new SimpleAsyncTaskExecutor());

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/ok", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.createContext("/broken", exchange -> {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        server.createContext("/stalled", exchange -> {
            exchange.sendResponseHeaders(200, 10);
            OutputStream body = exchange.getResponseBody();
            body.write(1);
            body.flush();
            // The rest never comes: only a limit on the whole answer ends the request.
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void anExpectedStatusIsUpWithItsDuration() {
        // when
        Outcome outcome = http.probe(check("/ok"));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.UP);
        assertThat(outcome.duration()).isPositive();
    }

    @Test
    void anotherStatusIsDownAndNamed() {
        // when
        Outcome outcome = http.probe(check("/broken"));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.DOWN);
        assertThat(outcome.message()).contains("HTTP 500");
    }

    @ParameterizedTest
    @CsvSource({"/ok, DOWN", "/broken, UP"})
    void aStatusThatMustNotComeIsDownAndEveryOtherIsUp(String path, CheckStatus expected) {
        // given
        URI url = address(path);
        HttpCheckSettings check = settings(url, null, Set.of(200));

        // when
        Outcome outcome = http.probe(check);

        // then
        assertThat(outcome.status()).isEqualTo(expected);
    }

    @Test
    void aBodyThatNeverEndsRunsIntoTheTimeLimit() {
        // when
        Outcome outcome = http.probe(check("/stalled"));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.DOWN);
        assertThat(outcome.message()).contains("limit czasu");
    }

    @Test
    void nothingListeningIsDown() throws IOException {
        // given
        int closed = closedPort();
        URI url = URI.create("http://localhost:" + closed);

        // when
        Outcome outcome = http.probe(settings(url));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.DOWN);
    }

    @Test
    void theClosedPortsOfAnExpectedOpenCheckAreNamed() throws IOException {
        // given
        int closed = closedPort();
        int open = server.getAddress().getPort();

        // when
        Outcome outcome = ports.probe(portCheck(PortExpectation.OPEN, open, closed));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.DOWN);
        assertThat(outcome.message()).isEqualTo("Zamknięte porty: " + closed);
    }

    @Test
    void portsExpectedClosedAreUpWhenNothingAnswers() throws IOException {
        // given
        int closed = closedPort();

        // when
        Outcome outcome = ports.probe(portCheck(PortExpectation.CLOSED, closed));

        // then
        assertThat(outcome.status()).isEqualTo(CheckStatus.UP);
    }

    private static int closedPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private URI address(String path) {
        int port = server.getAddress().getPort();
        return URI.create("http://localhost:" + port + path);
    }

    private HttpCheckSettings check(String path) {
        URI url = address(path);
        return settings(url);
    }

    private static HttpCheckSettings settings(URI url) {
        return settings(url, Set.of(200), null);
    }

    private static HttpCheckSettings settings(
            URI url, @Nullable Set<Integer> expected, @Nullable Set<Integer> unexpected) {
        Duration every = Duration.ofMinutes(1);
        Duration timeout = Duration.ofSeconds(1);
        Duration warning = Duration.ofDays(14);
        return new HttpCheckSettings("test", "g", url, every, timeout, expected, unexpected, 1, warning);
    }

    private static PortCheckSettings portCheck(PortExpectation expect, int... ports) {
        List<String> entries =
                java.util.Arrays.stream(ports).mapToObj(String::valueOf).toList();
        Duration timeout = Duration.ofSeconds(1);
        return new PortCheckSettings("test", "g", "localhost", entries, expect, Duration.ofMinutes(1), timeout, 1);
    }
}
