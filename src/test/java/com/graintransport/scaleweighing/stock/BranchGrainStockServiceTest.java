package com.graintransport.scaleweighing.stock;

import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.branch.BranchRepository;
import com.graintransport.scaleweighing.graintype.GrainType;
import com.graintransport.scaleweighing.graintype.GrainTypeRepository;
import com.graintransport.scaleweighing.pricing.PricingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BranchGrainStockServiceTest {

    @Mock
    private BranchGrainStockRepository stockRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private GrainTypeRepository grainTypeRepository;

    @Mock
    private Branch branch;

    @Mock
    private GrainType grainType;

    private PricingProperties pricingProperties;
    private BranchGrainStockService service;

    private final UUID branchId = UUID.randomUUID();
    private final UUID grainTypeId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        pricingProperties = new PricingProperties();
        pricingProperties.setDefaultReferenceCapacityTons(BigDecimal.valueOf(500));
        service = new BranchGrainStockService(stockRepository, branchRepository, grainTypeRepository, pricingProperties);

        lenient().when(branch.getId()).thenReturn(branchId);
        lenient().when(grainType.getId()).thenReturn(grainTypeId);
    }

    @Test
    void firstDeliveryToEmptyStock_usesConfiguredDefaultCapacity_notTheLoadItself() {
        // Reproduces the reported bug: grain was scarce (no stock record yet, i.e. zero
        // available) right before this truck arrived with a small load. The reference
        // capacity used to auto-create the stock record must NOT equal the load itself
        // (that would make the branch look 100% full immediately after a scarce delivery).
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId)).thenReturn(Optional.empty());

        ArgumentCaptor<BranchGrainStock> savedCaptor = ArgumentCaptor.forClass(BranchGrainStock.class);
        when(stockRepository.save(savedCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        BigDecimal smallLoadTons = BigDecimal.valueOf(3.54);
        service.incrementStock(branch, grainType, smallLoadTons);

        BranchGrainStock created = savedCaptor.getValue();
        assertThat(created.getReferenceCapacityTons()).isEqualByComparingTo("500");
        assertThat(created.getReferenceCapacityTons()).isNotEqualByComparingTo(smallLoadTons);
        assertThat(created.getAvailableQuantityTons()).isEqualByComparingTo(smallLoadTons);
    }

    @Test
    void subsequentDelivery_incrementsExistingStock_capacityUnchanged() {
        BranchGrainStock existing = new BranchGrainStock(branch, grainType, BigDecimal.valueOf(10), BigDecimal.valueOf(500));
        when(stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId)).thenReturn(Optional.of(existing));

        service.incrementStock(branch, grainType, BigDecimal.valueOf(5));

        assertThat(existing.getAvailableQuantityTons()).isEqualByComparingTo("15");
        assertThat(existing.getReferenceCapacityTons()).isEqualByComparingTo("500");
        verify(stockRepository, never()).save(any());
    }
}
