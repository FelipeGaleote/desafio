package com.graintransport.scaleweighing.pricing;

import com.graintransport.scaleweighing.stock.BranchGrainStock;
import com.graintransport.scaleweighing.stock.BranchGrainStockRepository;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.pricing.dto.MarginCalculationResult;
import com.graintransport.scaleweighing.graintype.GrainType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarginCalculationServiceTest {

    @Mock
    private BranchGrainStockRepository stockRepository;

    private PricingProperties pricingProperties;
    private MarginCalculationService service;

    private final UUID branchId = UUID.randomUUID();
    private final UUID grainTypeId = UUID.randomUUID();
    private final BigDecimal costPerTon = BigDecimal.valueOf(1000);

    @BeforeEach
    void setUp() {
        pricingProperties = new PricingProperties();
        pricingProperties.setMinMargin(BigDecimal.valueOf(0.05));
        pricingProperties.setMaxMargin(BigDecimal.valueOf(0.20));
        service = new MarginCalculationService(stockRepository, pricingProperties);
    }

    private BranchGrainStock stockWith(BigDecimal available, BigDecimal capacity) {
        Branch branch = new Branch("Test Branch", "F1", "City", "SP");
        GrainType grainType = new GrainType("Soybean", "SOY", costPerTon);
        return new BranchGrainStock(branch, grainType, available, capacity);
    }

    @Test
    void zeroStock_resultsInMaximumMargin() {
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId))
                .thenReturn(Optional.of(stockWith(BigDecimal.ZERO, BigDecimal.valueOf(100))));

        MarginCalculationResult result = service.calculateMargin(branchId, grainTypeId, costPerTon);

        assertThat(result.margin()).isEqualByComparingTo("0.20");
    }

    @Test
    void stockAtReferenceCapacity_resultsInMinimumMargin() {
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId))
                .thenReturn(Optional.of(stockWith(BigDecimal.valueOf(100), BigDecimal.valueOf(100))));

        MarginCalculationResult result = service.calculateMargin(branchId, grainTypeId, costPerTon);

        assertThat(result.margin()).isEqualByComparingTo("0.05");
    }

    @Test
    void stockAtHalfCapacity_resultsInIntermediateMargin() {
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId))
                .thenReturn(Optional.of(stockWith(BigDecimal.valueOf(50), BigDecimal.valueOf(100))));

        MarginCalculationResult result = service.calculateMargin(branchId, grainTypeId, costPerTon);

        assertThat(result.margin()).isEqualByComparingTo("0.125");
    }

    @Test
    void stockAboveCapacity_clampsToMinimumMargin() {
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId))
                .thenReturn(Optional.of(stockWith(BigDecimal.valueOf(150), BigDecimal.valueOf(100))));

        MarginCalculationResult result = service.calculateMargin(branchId, grainTypeId, costPerTon);

        assertThat(result.margin()).isEqualByComparingTo("0.05");
    }

    @Test
    void noStockRecord_assumesMaximumScarcity() {
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId))
                .thenReturn(Optional.empty());

        MarginCalculationResult result = service.calculateMargin(branchId, grainTypeId, costPerTon);

        assertThat(result.margin()).isEqualByComparingTo("0.20");
        assertThat(result.salePricePerTon()).isEqualByComparingTo("1200.00");
    }
}
