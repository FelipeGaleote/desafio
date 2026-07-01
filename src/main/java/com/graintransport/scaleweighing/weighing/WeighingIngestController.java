package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.common.exception.ServiceOverloadedException;
import com.graintransport.scaleweighing.weighing.dto.WeighingEspIngestRequest;
import com.graintransport.scaleweighing.stabilization.StabilizationEngine;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

/**
 * Endpoint called by each scale's ESP32 every 100ms while a truck is present.
 * Authenticated by ScaleApiKeyFilter (X-Scale-Api-Key header), which only applies to
 * the /api/v1/ingest prefix.
 *
 * The reading is handed off to a dedicated executor and this method returns
 * immediately: StabilizationEngine.onReading can block on a per-scale lock and, on
 * stabilization, a synchronous database write, and running that on the Tomcat
 * request thread would tie up the HTTP thread pool under load from many scales
 * posting every 100ms.
 */
@RestController
@RequestMapping("/api/v1/ingest")
public class WeighingIngestController {

    private final StabilizationEngine stabilizationEngine;
    private final ExecutorService weighingIngestionExecutor;

    public WeighingIngestController(StabilizationEngine stabilizationEngine, ExecutorService weighingIngestionExecutor) {
        this.stabilizationEngine = stabilizationEngine;
        this.weighingIngestionExecutor = weighingIngestionExecutor;
    }

    @PostMapping("/weighings")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void ingest(@Valid @RequestBody WeighingEspIngestRequest request) {
        String plate = request.plate().toUpperCase();
        try {
            weighingIngestionExecutor.execute(() -> stabilizationEngine.onReading(request.id(), plate, request.weight()));
        } catch (RejectedExecutionException e) {
            throw new ServiceOverloadedException("Too many readings in flight, please retry");
        }
    }
}
