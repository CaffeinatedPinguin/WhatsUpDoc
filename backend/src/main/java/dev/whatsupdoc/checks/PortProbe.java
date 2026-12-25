package dev.whatsupdoc.checks;

import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.settings.PortCheckSettings;
import dev.whatsupdoc.settings.PortExpectation;
import dev.whatsupdoc.settings.PortRanges;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

/** Tries a TCP connection to every port and reports the ones that differ from what is expected. */
@Slf4j
@Component
class PortProbe {

    private final AsyncTaskExecutor executor;

    PortProbe(@Qualifier("probeExecutor") AsyncTaskExecutor executor) {
        this.executor = executor;
    }

    Outcome probe(PortCheckSettings check) {
        try {
            InetAddress address = InetAddress.getByName(check.host());
            return scan(check, address);
        } catch (UnknownHostException e) {
            String host = check.host();
            log.debug("Cannot resolve {}", host, e);
            return Outcome.down("Nie można rozwiązać nazwy " + host);
        }
    }

    private Outcome scan(PortCheckSettings check, InetAddress address) {
        long started = System.nanoTime();
        List<Verdict> verdicts = verdicts(check, address);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        String problem = problem(check, verdicts);
        return problem == null ? Outcome.up(elapsed) : new Outcome(CheckStatus.DOWN, elapsed, problem);
    }

    private static @Nullable String problem(PortCheckSettings check, List<Verdict> verdicts) {
        if (verdicts.stream().anyMatch(verdict -> verdict.answer() == PortAnswer.UNREACHABLE)) {
            // Without a network nothing is known about the ports, least of all that they are closed.
            return "Brak łączności z " + check.host();
        }
        boolean expectOpen = check.expect() == PortExpectation.OPEN;
        List<Integer> unexpected = verdicts.stream()
                .filter(verdict -> (verdict.answer() == PortAnswer.OPEN) != expectOpen)
                .map(Verdict::port)
                .toList();
        String label = expectOpen ? "Zamknięte porty: " : "Otwarte porty: ";
        return unexpected.isEmpty() ? null : label + PortRanges.format(unexpected);
    }

    private List<Verdict> verdicts(PortCheckSettings check, InetAddress address) {
        Duration timeout = check.timeout();
        List<CompletableFuture<Verdict>> verdicts = check.portNumbers().stream()
                .map(port ->
                        CompletableFuture.supplyAsync(() -> new Verdict(port, ask(address, port, timeout)), executor))
                .toList();
        return verdicts.stream().map(CompletableFuture::join).toList();
    }

    private static PortAnswer ask(InetAddress address, int port, Duration timeout) {
        try (Socket socket = new Socket()) {
            InetSocketAddress target = new InetSocketAddress(address, port);
            int millis = Math.toIntExact(timeout.toMillis());
            socket.connect(target, millis);
            return PortAnswer.OPEN;
        } catch (IOException e) {
            log.trace("Port {} of {} did not open", port, address, e);
            return PortAnswer.of(e);
        }
    }

    private record Verdict(int port, PortAnswer answer) {}
}
