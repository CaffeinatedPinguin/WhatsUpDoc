package dev.whatsupdoc.checks;

import dev.whatsupdoc.results.Outcome;
import dev.whatsupdoc.results.ResultRecorder;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import java.time.Duration;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/** Runs every HTTP and port check at its own interval, counted from the end of the previous run. */
@Component
@RequiredArgsConstructor
class CheckScheduler implements SchedulingConfigurer {

    private static final Duration START_DELAY = Duration.ofSeconds(1);

    private final WhatsUpDocProperties properties;

    private final CheckCatalog catalog;

    private final HttpProbe http;

    private final PortProbe ports;

    private final ResultRecorder recorder;

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        properties.http().forEach((id, check) -> schedule(registrar, check.every(), task(id, () -> http.probe(check))));
        properties
                .ports()
                .forEach((id, check) -> schedule(registrar, check.every(), task(id, () -> ports.probe(check))));
    }

    private Runnable task(String id, Supplier<Outcome> probe) {
        return () -> catalog.find(id).ifPresent(check -> recorder.record(check, probe.get()));
    }

    private static void schedule(ScheduledTaskRegistrar registrar, Duration every, Runnable task) {
        registrar.addFixedDelayTask(new IntervalTask(task, every, START_DELAY));
    }
}
