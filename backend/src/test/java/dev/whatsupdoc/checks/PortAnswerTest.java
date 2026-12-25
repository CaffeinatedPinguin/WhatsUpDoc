package dev.whatsupdoc.checks;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PortAnswerTest {

    private static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new ConnectException("Connection refused"), PortAnswer.REFUSED),
                Arguments.of(new SocketTimeoutException("Connect timed out"), PortAnswer.SILENT),
                Arguments.of(new NoRouteToHostException("No route to host"), PortAnswer.UNREACHABLE),
                Arguments.of(new SocketException("Network is unreachable"), PortAnswer.UNREACHABLE));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void aFailedConnectionIsNotAlwaysAClosedPort(IOException failure, PortAnswer answer) {
        // when
        PortAnswer told = PortAnswer.of(failure);

        // then
        assertThat(told).isEqualTo(answer);
    }
}
