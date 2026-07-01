package com.graintransport.scaleweighing.stabilization.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dedicated thread pool for processing scale readings, decoupled from the Tomcat
 * request threads that receive the ESP32's HTTP POSTs. Without this, the request
 * thread would run StabilizationEngine.onReading synchronously — including, on
 * stabilization, a blocking database write — and under load from hundreds of scales
 * posting every 100ms this quickly exhausts the HTTP thread pool. Here, the
 * controller only submits the reading and returns; this pool's worker threads do the
 * (occasionally slow) work. The bounded queue provides backpressure: once full, new
 * readings are rejected (mapped to 503) rather than growing memory unbounded — safe
 * to drop, since the ESP32 resends every 100ms and stabilization relies on a rolling
 * window, not any single sample.
 */
@Configuration
public class IngestionExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService weighingIngestionExecutor(StabilizationProperties properties) {
        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger counter = new AtomicInteger(1);

            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "weighing-ingest-" + counter.getAndIncrement());
                thread.setDaemon(true);
                return thread;
            }
        };

        return new ThreadPoolExecutor(
                properties.getIngestionThreadPoolSize(),
                properties.getIngestionThreadPoolSize(),
                0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(properties.getIngestionQueueCapacity()),
                threadFactory
                // Default AbortPolicy: throws RejectedExecutionException when the queue
                // is full, which the controller maps to 503 Service Unavailable.
        );
    }
}
