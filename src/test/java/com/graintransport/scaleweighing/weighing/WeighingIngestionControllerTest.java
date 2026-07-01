package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.scale.ScaleRepository;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.security.ApiKeyHasher;
import com.graintransport.scaleweighing.security.ScaleApiKeyFilter;
import com.graintransport.scaleweighing.stabilization.StabilizationEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WeighingIngestController.class)
@Import(ScaleApiKeyFilter.class)
class WeighingIngestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StabilizationEngine stabilizationEngine;

    @MockBean
    private ScaleRepository scaleRepository;

    @MockBean
    private ApiKeyHasher apiKeyHasher;

    @MockBean
    private ExecutorService weighingIngestionExecutor;

    private Scale scale;

    @BeforeEach
    void setUp() {
        Branch branch = new Branch("Branch Teste", "F1", "City", "SP");
        scale = new Scale("BAL-001", branch, "Scale 1", BigDecimal.ZERO, "hashed-key");

        // By default, run submitted tasks synchronously so the existing verify()
        // assertions on stabilizationEngine can observe the effect immediately.
        lenient().doAnswer(invocation -> {
            invocation.getArgument(0, Runnable.class).run();
            return null;
        }).when(weighingIngestionExecutor).execute(any());
    }

    @Test
    void validRequestWithCorrectKey_returns202() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scale));
        when(apiKeyHasher.matches(eq("valid-key"), any())).thenReturn(true);

        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .header("X-Scale-Api-Key", "valid-key")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":18540.5}"))
                .andExpect(status().isAccepted());

        verify(stabilizationEngine).onReading(eq("BAL-001"), eq("ABC1D23"), eq(BigDecimal.valueOf(18540.5)));
    }

    @Test
    void missingApiKeyHeader_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":18540.5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidKey_returns403() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scale));
        when(apiKeyHasher.matches(eq("wrong-key"), any())).thenReturn(false);

        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .header("X-Scale-Api-Key", "wrong-key")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":18540.5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownScale_returns401() throws Exception {
        when(scaleRepository.findById("BAL-999")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .header("X-Scale-Api-Key", "any-key")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-999\",\"plate\":\"ABC1D23\",\"weight\":18540.5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidPayload_missingPlate_returns400() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scale));
        when(apiKeyHasher.matches(eq("valid-key"), any())).thenReturn(true);

        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .header("X-Scale-Api-Key", "valid-key")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-001\",\"weight\":18540.5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void executorSaturated_returns503() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scale));
        when(apiKeyHasher.matches(eq("valid-key"), any())).thenReturn(true);
        doThrow(new RejectedExecutionException("queue full")).when(weighingIngestionExecutor).execute(any());

        mockMvc.perform(post("/api/v1/ingest/weighings")
                        .header("X-Scale-Api-Key", "valid-key")
                        .contentType("application/json")
                        .content("{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":18540.5}"))
                .andExpect(status().isServiceUnavailable());

        verifyNoInteractions(stabilizationEngine);
    }
}
