package com.graintransport.scaleweighing.stabilization;

import java.math.BigDecimal;

public record StabilizationResult(boolean stabilized, BigDecimal averageWeightKg, int sampleCount) {

    public static StabilizationResult notStabilized(int sampleCount) {
        return new StabilizationResult(false, null, sampleCount);
    }

    public static StabilizationResult stabilized(BigDecimal averageWeightKg, int sampleCount) {
        return new StabilizationResult(true, averageWeightKg, sampleCount);
    }
}
