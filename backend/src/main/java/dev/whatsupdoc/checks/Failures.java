package dev.whatsupdoc.checks;

import java.net.ConnectException;
import java.nio.channels.UnresolvedAddressException;
import java.util.Objects;
import java.util.stream.Stream;
import javax.net.ssl.SSLException;

/** A short text of why a request failed. */
final class Failures {

    private static final int MAX_LENGTH = 500;

    private Failures() {}

    static String describe(Exception failure) {
        Throwable cause = Objects.requireNonNullElse(failure.getCause(), failure);
        String text = text(cause);
        return text.length() <= MAX_LENGTH ? text : text.substring(0, MAX_LENGTH);
    }

    private static String text(Throwable cause) {
        Throwable telling = Stream.iterate(cause, Objects::nonNull, Throwable::getCause)
                .filter(current -> current instanceof UnresolvedAddressException || current instanceof SSLException)
                .findFirst()
                .orElse(cause);
        return switch (telling) {
            case UnresolvedAddressException _ -> "Nie można rozwiązać nazwy hosta";
            case SSLException tls -> "Błąd TLS: " + tls.getMessage();
            case ConnectException _ -> "Nie można się połączyć";
            default -> messageOf(telling);
        };
    }

    private static String messageOf(Throwable failure) {
        String kind = failure.getClass().getSimpleName();
        return Objects.requireNonNullElse(failure.getMessage(), kind);
    }
}
