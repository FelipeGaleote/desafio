package com.graintransport.scaleweighing.stabilization;

import com.graintransport.scaleweighing.weighing.WeighingService;
import com.graintransport.scaleweighing.stabilization.config.StabilizationProperties;
import com.graintransport.scaleweighing.transaction.TransportTransaction;
import com.graintransport.scaleweighing.transaction.TransportTransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StabilizationEngineConcurrencyTest {

    @Mock
    private TransportTransactionService transportTransactionService;

    @Mock
    private WeighingService weighingService;

    @Mock
    private TransportTransaction transactionMock;

    private StabilizationEngine engine;
    private StabilizationProperties properties;

    private static final UUID TRANSACTION_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        properties = new StabilizationProperties();
        properties.setWindowSize(5);
        properties.setThresholdKg(BigDecimal.valueOf(2.0));
        properties.setZeroWeightThresholdKg(BigDecimal.valueOf(50.0));

        SlidingWindowAmplitudeStrategy strategy = new SlidingWindowAmplitudeStrategy(properties);
        engine = new StabilizationEngine(strategy, properties, transportTransactionService, weighingService);
    }

    private void stubOpenTransaction(String plate) {
        lenient().when(transactionMock.getId()).thenReturn(TRANSACTION_ID);
        lenient().when(transportTransactionService.findOpenTransactionByPlate(plate)).thenReturn(Optional.of(transactionMock));
    }

    @Test
    void readingsConvergingTriggerSinglePersistCall() {
        stubOpenTransaction("ABC1D23");

        double[] readings = {1000, 1010, 990, 1005, 1000.2, 1000.5, 999.5, 1000.1, 1000.0, 1000.3};
        for (double r : readings) {
            engine.onReading("BAL-001", "ABC1D23", BigDecimal.valueOf(r));
        }

        verify(weighingService, times(1)).persistStabilized(eq("BAL-001"), eq(TRANSACTION_ID), any(), any(Instant.class));
    }

    @Test
    void retriesAfterStabilizationAreIgnored() {
        stubOpenTransaction("ABC1D23");

        double[] readings = {1000, 1000, 1000, 1000, 1000};
        for (double r : readings) {
            engine.onReading("BAL-001", "ABC1D23", BigDecimal.valueOf(r));
        }
        // ESP32 resends (retry) the same reading several times after stabilization
        for (int i = 0; i < 5; i++) {
            engine.onReading("BAL-001", "ABC1D23", BigDecimal.valueOf(1000));
        }

        verify(weighingService, times(1)).persistStabilized(anyString(), any(UUID.class), any(), any(Instant.class));
    }

    @Test
    void truckLeavingResetsStateForNextTruck() {
        stubOpenTransaction("ABC1D23");

        double[] readings = {1000, 1000, 1000, 1000, 1000};
        for (double r : readings) {
            engine.onReading("BAL-001", "ABC1D23", BigDecimal.valueOf(r));
        }
        // truck leaves the scale
        engine.onReading("BAL-001", "ABC1D23", BigDecimal.valueOf(5));

        // new truck arrives
        for (double r : readings) {
            engine.onReading("BAL-001", "DEF4G56", BigDecimal.valueOf(r));
        }

        verify(weighingService, times(1)).persistStabilized(eq("BAL-001"), any(), any(), any());
    }

    @Test
    void noOpenTransactionForPlate_doesNotPersist() {
        when(transportTransactionService.findOpenTransactionByPlate("ZZZ9Z99")).thenReturn(Optional.empty());

        double[] readings = {1000, 1000, 1000, 1000, 1000};
        for (double r : readings) {
            engine.onReading("BAL-002", "ZZZ9Z99", BigDecimal.valueOf(r));
        }

        verifyNoInteractions(weighingService);
    }

    @Test
    void differentScalesDoNotInterfereUnderConcurrentLoad() throws InterruptedException {
        int scaleCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(scaleCount);
        CountDownLatch latch = new CountDownLatch(scaleCount);
        AtomicInteger errors = new AtomicInteger();

        // Set up all stubs before firing the threads: Mockito does not guarantee
        // safety when configuring stubs on a mock concurrently with invocations of it.
        for (int i = 0; i < scaleCount; i++) {
            stubOpenTransaction("PLT" + i);
        }

        for (int i = 0; i < scaleCount; i++) {
            String scaleId = "BAL-" + i;
            String plate = "PLT" + i;
            executor.submit(() -> {
                try {
                    double[] readings = {1000, 1010, 990, 1000.2, 1000.5, 999.5, 1000.1, 1000.0};
                    for (double r : readings) {
                        engine.onReading(scaleId, plate, BigDecimal.valueOf(r));
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean finished = latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(finished).isTrue();
        assertThat(errors.get()).isZero();
        verify(weighingService, times(scaleCount)).persistStabilized(anyString(), any(), any(), any());
    }
}
