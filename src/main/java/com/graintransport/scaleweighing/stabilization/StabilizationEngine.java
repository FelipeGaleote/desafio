package com.graintransport.scaleweighing.stabilization;

import com.graintransport.scaleweighing.weighing.WeighingService;
import com.graintransport.scaleweighing.stabilization.config.StabilizationProperties;
import com.graintransport.scaleweighing.transaction.TransportTransaction;
import com.graintransport.scaleweighing.transaction.TransportTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Orchestrates weighing stabilization per scale. Keeps a buffer and state machine per
 * scale in a ConcurrentHashMap keyed by scale id; each buffer has its own lock, so
 * different scales never block each other.
 */
@Component
public class StabilizationEngine {

    private static final Logger log = LoggerFactory.getLogger(StabilizationEngine.class);

    private final ConcurrentHashMap<String, ScaleReadingBuffer> buffers = new ConcurrentHashMap<>();

    private final StabilizationStrategy strategy;
    private final StabilizationProperties properties;
    private final TransportTransactionService transportTransactionService;
    private final WeighingService weighingService;

    public StabilizationEngine(StabilizationStrategy strategy,
                                StabilizationProperties properties,
                                TransportTransactionService transportTransactionService,
                                WeighingService weighingService) {
        this.strategy = strategy;
        this.properties = properties;
        this.transportTransactionService = transportTransactionService;
        this.weighingService = weighingService;
    }

    public void onReading(String scaleId, String plate, BigDecimal weightKg) {
        ScaleReadingBuffer buffer = buffers.computeIfAbsent(scaleId, ScaleReadingBuffer::new);
        ReentrantLock lock = buffer.getLock();
        lock.lock();
        try {
            buffer.touch();

            boolean truckPresent = weightKg.compareTo(properties.getZeroWeightThresholdKg()) >= 0;

            if (!truckPresent) {
                if (buffer.getState() != ScaleState.WAITING_TRUCK) {
                    log.debug("Scale {} dropped back to zero, resetting buffer (previous plate={})", scaleId, buffer.getCorrelatedPlate());
                    buffer.reset();
                }
                return;
            }

            if (buffer.getState() == ScaleState.WAITING_TRUCK) {
                onTruckArrived(buffer, scaleId, plate);
            }

            if (buffer.getState() == ScaleState.STABILIZED_PENDING_RESET) {
                // Already persisted for this truck; ignore further readings until it leaves the scale.
                return;
            }

            evaluateAccumulating(buffer, scaleId, weightKg);
        } finally {
            lock.unlock();
        }
    }

    private void onTruckArrived(ScaleReadingBuffer buffer, String scaleId, String plate) {
        buffer.setState(ScaleState.ACCUMULATING);
        buffer.setCorrelatedPlate(plate);
        buffer.getWindow().clear();

        Optional<TransportTransaction> transaction = transportTransactionService.findOpenTransactionByPlate(plate);
        if (transaction.isPresent()) {
            buffer.setCorrelatedTransactionId(transaction.get().getId());
        } else {
            buffer.setCorrelatedTransactionId(null);
            log.warn("Scale {}: truck with plate {} arrived without an open transport transaction", scaleId, plate);
        }
    }

    private void evaluateAccumulating(ScaleReadingBuffer buffer, String scaleId, BigDecimal weightKg) {
        StabilizationResult result = strategy.evaluate(buffer.getWindow(), weightKg);
        buffer.addReading(weightKg, properties.getWindowSize());

        if (!result.stabilized()) {
            return;
        }

        UUID transactionId = buffer.getCorrelatedTransactionId();
        if (transactionId == null) {
            log.warn("Scale {}: weight stabilized for plate {} but no correlated transaction, discarding", scaleId, buffer.getCorrelatedPlate());
        } else {
            weighingService.persistStabilized(scaleId, transactionId, result.averageWeightKg(), Instant.now());
        }
        buffer.setState(ScaleState.STABILIZED_PENDING_RESET);
    }

    /**
     * Defensive cleanup: resets buffers that stopped receiving readings (e.g. an ESP32
     * that lost connection mid-weighing), preventing a scale from getting stuck
     * indefinitely waiting for a truck that never reported again.
     */
    @Scheduled(fixedDelay = 30_000)
    public void sweepStaleBuffers() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(properties.getStaleBufferTimeoutMinutes()));
        for (ScaleReadingBuffer buffer : buffers.values()) {
            if (buffer.getState() == ScaleState.WAITING_TRUCK) {
                continue;
            }
            ReentrantLock lock = buffer.getLock();
            lock.lock();
            try {
                if (buffer.getState() != ScaleState.WAITING_TRUCK && buffer.getLastReadingAt().isBefore(cutoff)) {
                    log.warn("Scale {} has had no readings since {}, resetting stale buffer", buffer.getScaleId(), buffer.getLastReadingAt());
                    buffer.reset();
                }
            } finally {
                lock.unlock();
            }
        }
    }
}
