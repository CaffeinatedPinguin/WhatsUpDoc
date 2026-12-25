package dev.whatsupdoc.checks;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.settings.HttpCheckSettings;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * One request on a new connection, so the measured time includes the connection. The time limit covers the
 * whole answer, the body included.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class HttpProbe {

    private static final int REDIRECT_CLASS = 3;

    private static final int STATUS_CLASS_SIZE = 100;

    private final CertificateExpiry certificates;

    Outcome probe(HttpCheckSettings check) {
        HttpClient client = client(check);
        try {
            return request(client, check);
        } finally {
            client.shutdownNow();
        }
    }

    private Outcome request(HttpClient client, HttpCheckSettings check) {
        HttpRequest request = HttpRequest.newBuilder(check.url())
                .header(HttpHeaders.USER_AGENT, "whatsupdoc")
                .GET()
                .build();
        Duration timeout = check.timeout();
        long limit = timeout.toMillis();
        long started = System.nanoTime();
        CompletableFuture<HttpResponse<Void>> pending =
                client.sendAsync(request, HttpResponse.BodyHandlers.discarding());
        String failure;
        try {
            HttpResponse<Void> response = pending.get(limit, TimeUnit.MILLISECONDS);
            Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
            return judge(check, response, elapsed);
        } catch (TimeoutException e) {
            log.debug("Check {} timed out", check.name(), e);
            long seconds = timeout.toSeconds();
            failure = "Przekroczono limit czasu " + seconds + " s";
        } catch (ExecutionException e) {
            log.debug("Check {} failed", check.name(), e);
            failure = Failures.describe(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.debug("Check {} was interrupted", check.name(), e);
            failure = "Przerwano";
        }
        return Outcome.down(failure);
    }

    private static HttpClient client(HttpCheckSettings check) {
        HttpClient.Redirect redirects =
                judgesFirstAnswer(check) ? HttpClient.Redirect.NEVER : HttpClient.Redirect.NORMAL;
        return HttpClient.newBuilder()
                .connectTimeout(check.timeout())
                .followRedirects(redirects)
                .build();
    }

    /**
     * A redirect is followed only when a final status is expected. An expected redirect, and a status that
     * must not come, are about the answer of the address itself.
     */
    private static boolean judgesFirstAnswer(HttpCheckSettings check) {
        var expected = check.expectedStatus();
        return expected == null || expected.stream().anyMatch(code -> code / STATUS_CLASS_SIZE == REDIRECT_CLASS);
    }

    private Outcome judge(HttpCheckSettings check, HttpResponse<Void> response, Duration elapsed) {
        int code = response.statusCode();
        if (!check.accepts(code)) {
            var expected = check.expectedStatus();
            String rule = expected == null ? "nie może być " + check.unexpectedStatus() : "oczekiwano " + expected;
            String message = "HTTP " + code + ", " + rule;
            return new Outcome(CheckStatus.DOWN, elapsed, message);
        }
        Duration warnBefore = check.certificateWarning();
        String warning = response.sslSession()
                .map(session -> certificates.warning(session, warnBefore))
                .orElse(null);
        return new Outcome(warning == null ? CheckStatus.UP : CheckStatus.WARN, elapsed, warning);
    }
}
