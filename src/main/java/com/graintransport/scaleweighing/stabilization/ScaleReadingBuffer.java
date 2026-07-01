package com.graintransport.scaleweighing.stabilization;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Mutable state for a specific scale. Each scale has its own lock, so readings
 * from different scales never contend with each other.
 */
public class ScaleReadingBuffer {

    private final String scaleId;
    private final Deque<BigDecimal> window = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock();

    private ScaleState state = ScaleState.WAITING_TRUCK;
    private String correlatedPlate;
    private UUID correlatedTransactionId;
    private volatile Instant lastReadingAt = Instant.now();

    public ScaleReadingBuffer(String scaleId) {
        this.scaleId = scaleId;
    }

    public String getScaleId() {
        return scaleId;
    }

    public Deque<BigDecimal> getWindow() {
        return window;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    public ScaleState getState() {
        return state;
    }

    public void setState(ScaleState state) {
        this.state = state;
    }

    public String getCorrelatedPlate() {
        return correlatedPlate;
    }

    public void setCorrelatedPlate(String correlatedPlate) {
        this.correlatedPlate = correlatedPlate;
    }

    public UUID getCorrelatedTransactionId() {
        return correlatedTransactionId;
    }

    public void setCorrelatedTransactionId(UUID correlatedTransactionId) {
        this.correlatedTransactionId = correlatedTransactionId;
    }

    public Instant getLastReadingAt() {
        return lastReadingAt;
    }

    public void touch() {
        this.lastReadingAt = Instant.now();
    }

    public void reset() {
        window.clear();
        state = ScaleState.WAITING_TRUCK;
        correlatedPlate = null;
        correlatedTransactionId = null;
    }

    public void addReading(BigDecimal readingKg, int maxWindowSize) {
        window.addLast(readingKg);
        while (window.size() > maxWindowSize) {
            window.removeFirst();
        }
    }
}
