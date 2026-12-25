package dev.whatsupdoc.checks;

import java.security.cert.X509Certificate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Warns when the certificate of a server runs out soon. */
@Slf4j
@Component
@RequiredArgsConstructor
class CertificateExpiry {

    private final Clock clock;

    /** Null while the certificate is valid for longer than {@code warnBefore}. */
    @Nullable
    String warning(SSLSession session, Duration warnBefore) {
        Instant now = clock.instant();
        Instant expiry = expiry(session);
        if (expiry == null || expiry.minus(warnBefore).isAfter(now)) {
            return null;
        }
        LocalDate day = LocalDate.ofInstant(expiry, ZoneOffset.UTC);
        long days = Duration.between(now, expiry).toDays();
        return "Certyfikat wygasa " + day + " (za " + days + " dni)";
    }

    private static @Nullable Instant expiry(SSLSession session) {
        try {
            X509Certificate certificate = (X509Certificate) session.getPeerCertificates()[0];
            return certificate.getNotAfter().toInstant();
        } catch (SSLPeerUnverifiedException e) {
            log.warn("Cannot read the certificate of {}", session.getPeerHost(), e);
            return null;
        }
    }
}
