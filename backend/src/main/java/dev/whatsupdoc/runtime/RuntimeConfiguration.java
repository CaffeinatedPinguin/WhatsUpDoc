package dev.whatsupdoc.runtime;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** The only place that creates the clock and threads; everything else gets them injected. */
@Configuration(proxyBeanMethods = false)
class RuntimeConfiguration {

    private static final int SCHEDULER_THREADS = 32;

    private static final int PARALLEL_PORT_PROBES = 128;

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    TaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(SCHEDULER_THREADS);
        scheduler.setThreadNamePrefix("scheduled-");
        return scheduler;
    }

    @Bean
    AsyncTaskExecutor probeExecutor() {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("probe-");
        executor.setVirtualThreads(true);
        executor.setConcurrencyLimit(PARALLEL_PORT_PROBES);
        return executor;
    }
}
