package com.graintransport.scaleweighing.stabilization;

import com.graintransport.scaleweighing.stabilization.config.StabilizationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;

import static org.assertj.core.api.Assertions.assertThat;

class SlidingWindowAmplitudeStrategyTest {

    private StabilizationProperties properties;
    private SlidingWindowAmplitudeStrategy strategy;

    @BeforeEach
    void setUp() {
        properties = new StabilizationProperties();
        properties.setWindowSize(5);
        properties.setThresholdKg(BigDecimal.valueOf(2.0));
        strategy = new SlidingWindowAmplitudeStrategy(properties);
    }

    @Test
    void doesNotStabilizeWhileWindowIsNotFull() {
        Deque<BigDecimal> window = new ArrayDeque<>();
        StabilizationResult result = strategy.evaluate(window, BigDecimal.valueOf(1000));

        assertThat(result.stabilized()).isFalse();
        assertThat(result.sampleCount()).isEqualTo(1);
    }

    @Test
    void doesNotStabilizeWhenWindowFullButOscillationAboveThreshold() {
        Deque<BigDecimal> window = new ArrayDeque<>();
        window.addLast(BigDecimal.valueOf(1000));
        window.addLast(BigDecimal.valueOf(1010));
        window.addLast(BigDecimal.valueOf(990));
        window.addLast(BigDecimal.valueOf(1005));

        StabilizationResult result = strategy.evaluate(window, BigDecimal.valueOf(1020));

        assertThat(result.stabilized()).isFalse();
        assertThat(result.sampleCount()).isEqualTo(5);
    }

    @Test
    void stabilizesWhenWindowFullWithOscillationBelowThreshold() {
        Deque<BigDecimal> window = new ArrayDeque<>();
        window.addLast(BigDecimal.valueOf(1000.0));
        window.addLast(BigDecimal.valueOf(1000.5));
        window.addLast(BigDecimal.valueOf(999.5));
        window.addLast(BigDecimal.valueOf(1000.2));

        StabilizationResult result = strategy.evaluate(window, BigDecimal.valueOf(1000.8));

        assertThat(result.stabilized()).isTrue();
        assertThat(result.sampleCount()).isEqualTo(5);
        assertThat(result.averageWeightKg()).isCloseTo(BigDecimal.valueOf(1000.2), org.assertj.core.data.Percentage.withPercentage(0.1));
    }

    @Test
    void stabilizesExactlyAtThreshold() {
        properties.setThresholdKg(BigDecimal.valueOf(2.0));
        Deque<BigDecimal> window = new ArrayDeque<>();
        window.addLast(BigDecimal.valueOf(1000));
        window.addLast(BigDecimal.valueOf(1000));
        window.addLast(BigDecimal.valueOf(1000));
        window.addLast(BigDecimal.valueOf(1000));

        StabilizationResult result = strategy.evaluate(window, BigDecimal.valueOf(1002));

        assertThat(result.stabilized()).isTrue();
    }

    @Test
    void outlierIsolatedKeepsWindowUnstableUntilEvicted() {
        properties.setWindowSize(3);
        Deque<BigDecimal> window = new ArrayDeque<>();

        // Simulates the same pattern as StabilizationEngine: evaluates with the current window + new
        // reading, then inserts the reading into the window (respecting capacity).
        double[] readings = {1000, 1000, 1500, 1000, 1000, 1000};
        StabilizationResult lastResult = null;
        for (int i = 0; i < readings.length; i++) {
            BigDecimal reading = BigDecimal.valueOf(readings[i]);
            lastResult = strategy.evaluate(window, reading);
            window.addLast(reading);
            while (window.size() > 3) {
                window.removeFirst();
            }
            if (i < readings.length - 1) {
                assertThat(lastResult.stabilized())
                        .as("should not stabilize while the outlier is still in the window (reading %d)", i)
                        .isFalse();
            }
        }

        assertThat(lastResult.stabilized())
                .as("should stabilize after the outlier is evicted from the window")
                .isTrue();
    }
}
