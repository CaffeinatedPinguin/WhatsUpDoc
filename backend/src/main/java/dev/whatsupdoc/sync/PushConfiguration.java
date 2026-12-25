package dev.whatsupdoc.sync;

import dev.whatsupdoc.settings.PushSettings;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.web.client.RestClient;

/** Schedules the delivery only when this instance has somewhere to send to. */
@Configuration(proxyBeanMethods = false)
class PushConfiguration {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    @Bean
    RestClient pushClient() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(TIMEOUT);
        return RestClient.builder().requestFactory(factory).build();
    }

    @Bean
    SchedulingConfigurer pushSchedule(WhatsUpDocProperties properties, PushSender sender) {
        return registrar -> {
            PushSettings push = properties.push();
            if (push != null) {
                registrar.addFixedDelayTask(() -> sender.push(push), push.every());
            }
        };
    }
}
