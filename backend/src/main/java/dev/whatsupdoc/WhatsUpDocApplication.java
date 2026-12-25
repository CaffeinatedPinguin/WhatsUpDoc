package dev.whatsupdoc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Entry point; there are no users, only static bearer tokens, so the generated default user is off. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class WhatsUpDocApplication {

    public static void main(String[] args) {
        SpringApplication.run(WhatsUpDocApplication.class, args);
    }
}
