package com.graintransport.scaleweighing.integration;

import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.scale.ScaleRepository;
import com.graintransport.scaleweighing.truck.Truck;
import com.graintransport.scaleweighing.truck.TruckRepository;
import com.graintransport.scaleweighing.stock.BranchGrainStock;
import com.graintransport.scaleweighing.stock.BranchGrainStockRepository;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.branch.BranchRepository;
import com.graintransport.scaleweighing.weighing.Weighing;
import com.graintransport.scaleweighing.weighing.WeighingRepository;
import com.graintransport.scaleweighing.security.ApiKeyHasher;
import com.graintransport.scaleweighing.graintype.GrainType;
import com.graintransport.scaleweighing.graintype.GrainTypeRepository;
import com.graintransport.scaleweighing.transaction.TransactionStatus;
import com.graintransport.scaleweighing.transaction.TransportTransaction;
import com.graintransport.scaleweighing.transaction.TransportTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WeighingIngestionIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("scale_weighing")
            .withUsername("scale_app")
            .withPassword("test");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private GrainTypeRepository grainTypeRepository;

    @Autowired
    private TruckRepository truckRepository;

    @Autowired
    private ScaleRepository scaleRepository;

    @Autowired
    private TransportTransactionRepository transportTransactionRepository;

    @Autowired
    private WeighingRepository weighingRepository;

    @Autowired
    private BranchGrainStockRepository branchGrainStockRepository;

    @Autowired
    private ApiKeyHasher apiKeyHasher;

    private Branch branch;
    private GrainType grainType;
    private Truck truck;
    private String plainTextApiKey;
    private TransportTransaction transaction;

    @BeforeEach
    void setUp() {
        // The Postgres container is shared across all @Test methods in this class, so
        // previous test data must be cleared first to avoid unique-constraint clashes.
        weighingRepository.deleteAll();
        transportTransactionRepository.deleteAll();
        branchGrainStockRepository.deleteAll();
        scaleRepository.deleteAll();
        truckRepository.deleteAll();
        grainTypeRepository.deleteAll();
        branchRepository.deleteAll();

        branch = branchRepository.save(new Branch("Central Branch", "FC01", "Sorriso", "MT"));
        grainType = grainTypeRepository.save(new GrainType("Soybean", "SOY", BigDecimal.valueOf(1500)));
        truck = truckRepository.save(new Truck("ABC1D23", "Volvo FH", BigDecimal.valueOf(15)));

        plainTextApiKey = apiKeyHasher.generatePlainTextKey();
        Scale scale = new Scale("BAL-INT-01", branch, "Integration test scale",
                BigDecimal.ZERO, apiKeyHasher.hash(plainTextApiKey));
        scaleRepository.save(scale);

        transaction = transportTransactionRepository.save(new TransportTransaction(truck, grainType, branch));
    }

    private ResponseEntity<String> sendReading(double weightKg) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Scale-Api-Key", plainTextApiKey);

        String body = "{\"id\":\"BAL-INT-01\",\"plate\":\"ABC1D23\",\"weight\":" + weightKg + "}";
        HttpEntity<String> entity = new HttpEntity<>(body, headers);

        return restTemplate.postForEntity("/api/v1/ingest/weighings", entity, String.class);
    }

    @Test
    void fullWeighingFlowPersistsOnlyOnceEvenWithRetries() {
        // 5-reading window (test config): 3 noisy readings followed by 5 identical
        // readings make the window converge exactly to 18540kg (18.54t).
        double[] readings = {18000, 18410, 17950, 18540, 18540, 18540, 18540, 18540};
        for (double reading : readings) {
            ResponseEntity<String> response = sendReading(reading);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        }

        // ESP32 resends (retry) the same plateau reading several times
        for (int i = 0; i < 5; i++) {
            sendReading(18540);
        }

        // Ingestion is processed asynchronously off the HTTP thread (see
        // WeighingIngestController), so the 202 response does not guarantee the
        // reading has been handled yet; poll until the stabilized weighing lands.
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(weighingRepository.findAll()).hasSize(1));

        List<Weighing> weighings = weighingRepository.findAll();
        assertThat(weighings).hasSize(1);

        Weighing weighing = weighings.get(0);
        assertThat(weighing.getPlate()).isEqualTo("ABC1D23");
        assertThat(weighing.getTareTons()).isEqualByComparingTo(BigDecimal.valueOf(15));
        assertThat(weighing.getNetWeightTons()).isEqualByComparingTo(BigDecimal.valueOf(3.540));

        TransportTransaction completed = transportTransactionRepository.findById(transaction.getId()).orElseThrow();
        assertThat(completed.getStatus()).isEqualTo(TransactionStatus.COMPLETED);

        Optional<BranchGrainStock> stock =
                branchGrainStockRepository.findByBranch_IdAndGrainType_Id(branch.getId(), grainType.getId());
        assertThat(stock).isPresent();
        assertThat(stock.get().getAvailableQuantityTons()).isGreaterThan(BigDecimal.ZERO);

        // Truck leaves the scale
        sendReading(10);
    }

    @Test
    void requestWithoutApiKeyReturns401() throws Exception {
        // Uses java.net.http.HttpClient directly instead of TestRestTemplate: the JDK's
        // legacy HttpURLConnection (which TestRestTemplate/SimpleClientHttpRequestFactory
        // relies on) throws HttpRetryException ("cannot retry due to server authentication,
        // in streaming mode") when a POST with a body receives a 401, instead of just
        // returning the response.
        String body = "{\"id\":\"BAL-INT-01\",\"plate\":\"ABC1D23\",\"weight\":18000}";
        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(restTemplate.getRootUri() + "/api/v1/ingest/weighings"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                .build();

        java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }
}
