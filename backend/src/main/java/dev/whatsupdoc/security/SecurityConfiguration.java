package dev.whatsupdoc.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Reading the status page needs nothing; writing needs a token from the configuration; everything else is
 * refused. There are no cookies, so there is no CSRF to protect against.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    SecurityFilterChain api(HttpSecurity http, BearerTokens tokens) {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new BearerTokenFilter(tokens), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/status", "/api/checks/**", "/healthz")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/heartbeats/**")
                        .hasRole(BearerTokens.HEARTBEAT_ROLE)
                        .requestMatchers(HttpMethod.POST, "/api/ingest")
                        .hasRole(BearerTokens.SOURCE_ROLE)
                        .requestMatchers(HttpMethod.PUT, "/api/pause/**")
                        .hasRole(BearerTokens.PAUSE_ROLE)
                        .requestMatchers(HttpMethod.DELETE, "/api/pause/**")
                        .hasRole(BearerTokens.PAUSE_ROLE)
                        .anyRequest()
                        .denyAll())
                .exceptionHandling(
                        errors -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }
}
