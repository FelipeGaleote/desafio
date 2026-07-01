package com.graintransport.scaleweighing.stabilization;

import com.graintransport.scaleweighing.stabilization.config.StabilizationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Default stabilization strategy: sliding window of the last N readings (~1s at 100ms/reading),
 * considered stabilized when the amplitude (max - min) of the full window falls below a configurable
 * threshold. The persisted weight is the arithmetic mean of the window, smoothing out point noise.
 */
@Component
public class SlidingWindowAmplitudeStrategy implements StabilizationStrategy {

    private final StabilizationProperties properties;

    public SlidingWindowAmplitudeStrategy(StabilizationProperties properties) {
        this.properties = properties;
    }

    @Override
    public StabilizationResult evaluate(Deque<BigDecimal> currentWindow, BigDecimal newReadingKg) {
        int windowSize = properties.getWindowSize();

        List<BigDecimal> combined = new ArrayList<>(currentWindow);
        combined.add(newReadingKg);
        if (combined.size() > windowSize) {
            combined = combined.subList(combined.size() - windowSize, combined.size());
        }

        if (combined.size() < windowSize) {
            return StabilizationResult.notStabilized(combined.size());
        }

        BigDecimal max = combined.stream().max(BigDecimal::compareTo).orElseThrow();
        BigDecimal min = combined.stream().min(BigDecimal::compareTo).orElseThrow();
        BigDecimal spread = max.subtract(min);

        if (spread.compareTo(properties.getThresholdKg()) > 0) {
            return StabilizationResult.notStabilized(combined.size());
        }

        BigDecimal sum = combined.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sum.divide(BigDecimal.valueOf(combined.size()), MathContext.DECIMAL64)
                .setScale(3, RoundingMode.HALF_UP);

        return StabilizationResult.stabilized(average, combined.size());
    }
}
