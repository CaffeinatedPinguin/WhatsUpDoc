package dev.whatsupdoc.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import dev.whatsupdoc.settings.ChannelSettings;
import dev.whatsupdoc.settings.ChannelType;
import dev.whatsupdoc.testsupport.IntegrationTest;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;

class NotificationIntegrationTest extends IntegrationTest {

    @Autowired
    private PushoverChannel pushover;

    @Autowired
    private Outbox outbox;

    @Autowired
    private JdbcAggregateTemplate aggregates;

    private final List<String> received = new ArrayList<>();

    private HttpServer server;

    private int answer = 200;

    @BeforeEach
    void startPushover() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            byte[] form = exchange.getRequestBody().readAllBytes();
            received.add(new String(form, StandardCharsets.UTF_8));
            byte[] body = "{\"status\":1}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopPushover() {
        server.stop(0);
    }

    @ParameterizedTest
    @CsvSource({"200, SENT", "400, REJECTED", "429, RETRY", "503, RETRY"})
    void theAnswerDecidesWhetherToTryAgain(int status, Delivery expected) {
        // given
        answer = status;

        // when
        Delivery delivery = pushover.deliver(settings(), new Alert("awaria", "HTTP 500"));

        // then
        assertThat(delivery).isEqualTo(expected);
    }

    @Test
    void theFormCarriesTheCredentialsAndTheText() {
        // when
        pushover.deliver(settings(), new Alert("awaria", "brak"));

        // then
        assertThat(received).containsExactly("token=app-token&user=user-key&title=awaria&message=brak");
    }

    @Test
    void anUnreachableServiceKeepsTheNotificationForLater() {
        // given
        Notification waiting = Notification.pending("phone", new Alert("awaria", "brak"), clock.instant());
        aggregates.insert(waiting);

        // when
        outbox.send();

        // then
        String state = jdbc.queryForObject("SELECT state FROM notification", String.class);
        Integer attempts = jdbc.queryForObject("SELECT attempts FROM notification", Integer.class);
        assertThat(state).isEqualTo("PENDING");
        assertThat(attempts).isOne();
    }

    @Test
    void aNewerMessageWaitsBehindOneThatIsToBeRetried() {
        // given
        Notification down = Notification.pending("phone", new Alert("awaria", "brak"), clock.instant())
                .after(Delivery.RETRY, clock.instant());
        aggregates.insert(down);
        clock.advance(Duration.ofSeconds(1));
        Notification up = Notification.pending("phone", new Alert("działa", "OK"), clock.instant());
        aggregates.insert(up);

        // when
        outbox.send();

        // then
        Integer tried = jdbc.queryForObject("SELECT sum(attempts) FROM notification", Integer.class);
        assertThat(tried).isOne();
    }

    @Test
    void aDayWithoutSuccessEndsTheRetries() {
        // given
        Notification old = Notification.pending("phone", new Alert("a", "b"), clock.instant());
        clock.advance(Duration.ofHours(25));

        // when
        Notification after = old.after(Delivery.RETRY, clock.instant());

        // then
        assertThat(after.state()).isEqualTo(Notification.State.FAILED);
    }

    private ChannelSettings settings() {
        int port = server.getAddress().getPort();
        URI url = URI.create("http://localhost:" + port + "/1/messages.json");
        return new ChannelSettings(ChannelType.PUSHOVER, "app-token", "user-key", url);
    }
}
