package dev.whatsupdoc.security;

import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Component;

/** The tokens of the configuration file; there are no accounts. */
@Component
@RequiredArgsConstructor
class BearerTokens {

    static final String HEARTBEAT_ROLE = "HEARTBEAT";

    static final String SOURCE_ROLE = "SOURCE";
    static final String PAUSE_ROLE = "PAUSE";

    private final WhatsUpDocProperties properties;

    Optional<Authentication> authenticate(String token) {
        byte[] given = token.getBytes(StandardCharsets.UTF_8);
        return grants().stream()
                .filter(grant -> grant.matches(given))
                .findFirst()
                .map(Grant::authentication);
    }

    private List<Grant> grants() {
        List<Grant> all = new ArrayList<>();
        String heartbeatToken = properties.heartbeatToken();
        if (heartbeatToken != null) {
            all.add(Grant.of(heartbeatToken, "heartbeat", HEARTBEAT_ROLE));
        }
        String pauseToken = properties.pauseToken();
        if (pauseToken != null) {
            all.add(Grant.of(pauseToken, "pause", PAUSE_ROLE));
        }
        properties.sources().forEach((id, source) -> {
            Grant grant = Grant.of(source.token(), id, SOURCE_ROLE);
            all.add(grant);
        });
        return all;
    }

    private record Grant(String token, Authentication authentication) {

        static Grant of(String token, String principal, String role) {
            var authorities = AuthorityUtils.createAuthorityList("ROLE_" + role);
            var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
            return new Grant(token, authentication);
        }

        boolean matches(byte[] given) {
            byte[] own = token.getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(own, given);
        }
    }
}
