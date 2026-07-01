package com.graintransport.scaleweighing.stabilization.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "scale-weighing.stabilization")
public class StabilizationProperties {

    /**
     * Number of readings in the sliding window used to evaluate stabilization.
     */
    private int windowSize = 10;

    /**
     * Maximum amplitude (max-min) in kg within the full window to consider it stabilized.
     */
    private BigDecimal thresholdKg = BigDecimal.valueOf(2.0);

    /**
     * Weight below which we consider that there is no truck on the scale.
     */
    private BigDecimal zeroWeightThresholdKg = BigDecimal.valueOf(50.0);

    /**
     * Time (minutes) without readings after which a scale buffer is considered stale
     * and reset by the periodic cleanup.
     */
    private long staleBufferTimeoutMinutes = 5;

    /**
     * Number of worker threads processing readings off the ingestion executor. These
     * threads run StabilizationEngine.onReading (including the occasional synchronous
     * DB write when a weighing stabilizes), decoupled from the Tomcat request threads
     * that receive the HTTP POSTs.
     */
    private int ingestionThreadPoolSize = 16;

    /**
     * Max number of pending readings buffered in the ingestion executor's queue before
     * new readings are rejected (503) instead of accepted. Readings are safe to drop
     * under overload since the ESP32 keeps resending every 100ms and stabilization is
     * based on a rolling window, not a single sample.
     */
    private int ingestionQueueCapacity = 2000;

    public int getWindowSize() {
        return windowSize;
    }

    public void setWindowSize(int windowSize) {
        this.windowSize = windowSize;
    }

    public BigDecimal getThresholdKg() {
        return thresholdKg;
    }

    public void setThresholdKg(BigDecimal thresholdKg) {
        this.thresholdKg = thresholdKg;
    }

    public BigDecimal getZeroWeightThresholdKg() {
        return zeroWeightThresholdKg;
    }

    public void setZeroWeightThresholdKg(BigDecimal zeroWeightThresholdKg) {
        this.zeroWeightThresholdKg = zeroWeightThresholdKg;
    }

    public long getStaleBufferTimeoutMinutes() {
        return staleBufferTimeoutMinutes;
    }

    public void setStaleBufferTimeoutMinutes(long staleBufferTimeoutMinutes) {
        this.staleBufferTimeoutMinutes = staleBufferTimeoutMinutes;
    }

    public int getIngestionThreadPoolSize() {
        return ingestionThreadPoolSize;
    }

    public void setIngestionThreadPoolSize(int ingestionThreadPoolSize) {
        this.ingestionThreadPoolSize = ingestionThreadPoolSize;
    }

    public int getIngestionQueueCapacity() {
        return ingestionQueueCapacity;
    }

    public void setIngestionQueueCapacity(int ingestionQueueCapacity) {
        this.ingestionQueueCapacity = ingestionQueueCapacity;
    }
}
