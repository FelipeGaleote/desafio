package com.graintransport.scaleweighing.stabilization;

import java.math.BigDecimal;
import java.util.Deque;

/**
 * Pluggable strategy (Strategy pattern) to decide whether a scale's weight reading
 * window has stabilized. Implementations must not have side effects on the received
 * window; buffer mutation is governed by the StabilizationEngine.
 */
public interface StabilizationStrategy {

    /**
     * Evaluates the current window (without the new reading inserted yet) together with the new reading.
     *
     * @param currentWindow readings currently in the buffer, oldest to most recent
     * @param newReadingKg  new reading received, in kg
     * @return result indicating whether the window (after considering the new reading) is stabilized
     */
    StabilizationResult evaluate(Deque<BigDecimal> currentWindow, BigDecimal newReadingKg);
}
