package dev.whatsupdoc.notifications;

import dev.whatsupdoc.settings.ChannelSettings;
import dev.whatsupdoc.settings.ChannelType;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** The Pushover message API: a form post that is accepted only with status 1. */
@Slf4j
@Component
class PushoverChannel implements NotificationChannel {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final RestClient client;

    PushoverChannel() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(TIMEOUT);
        client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public ChannelType type() {
        return ChannelType.PUSHOVER;
    }

    @Override
    public Delivery deliver(ChannelSettings settings, Alert alert) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        String token = Objects.requireNonNull(settings.token());
        String user = Objects.requireNonNull(settings.user());
        form.add("token", token);
        form.add("user", user);
        form.add("title", alert.title());
        form.add("message", alert.body());
        return send(settings, form);
    }

    private Delivery send(ChannelSettings settings, MultiValueMap<String, String> form) {
        Delivery delivery;
        try {
            Answer answer = client.post()
                    .uri(settings.url())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Answer.class);
            delivery = accepted(answer) ? Delivery.SENT : Delivery.REJECTED;
        } catch (HttpClientErrorException e) {
            log.warn("Pushover refused the notification with status {}", e.getStatusCode(), e);
            boolean tooMany = e.getStatusCode().isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS);
            delivery = tooMany ? Delivery.RETRY : Delivery.REJECTED;
        } catch (RestClientException e) {
            log.warn("Pushover is not reachable", e);
            delivery = Delivery.RETRY;
        }
        return delivery;
    }

    private static boolean accepted(@Nullable Answer answer) {
        return answer != null && answer.status() == 1;
    }

    record Answer(int status) {}
}
