package com.graintransport.scaleweighing.pricing;

import com.graintransport.scaleweighing.stock.BranchGrainStock;
import com.graintransport.scaleweighing.stock.BranchGrainStockRepository;
import com.graintransport.scaleweighing.pricing.dto.MarginCalculationResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

/**
 * Calculates the profit margin applied on top of a grain's purchase cost, varying
 * linearly between minMargin and maxMargin based on the branch's stock scarcity:
 * the lower the available quantity relative to the reference capacity, the higher the margin.
 */
@Service
public class MarginCalculationService {

    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final BranchGrainStockRepository stockRepository;
    private final PricingProperties pricingProperties;

    public MarginCalculationService(BranchGrainStockRepository stockRepository, PricingProperties pricingProperties) {
        this.stockRepository = stockRepository;
        this.pricingProperties = pricingProperties;
    }

    @Transactional(readOnly = true)
    public MarginCalculationResult calculateMargin(UUID branchId, UUID grainTypeId, BigDecimal costPerTon) {
        Optional<BranchGrainStock> stockOpt = stockRepository.findByBranch_IdAndGrainType_Id(branchId, grainTypeId);

        BigDecimal scarcity;
        BigDecimal availableQuantity;
        if (stockOpt.isEmpty()) {
            // No stock record: assume maximum scarcity (maximum margin) due to lack of data.
            scarcity = ONE;
            availableQuantity = ZERO;
        } else {
            BranchGrainStock stock = stockOpt.get();
            availableQuantity = stock.getAvailableQuantityTons();
            BigDecimal capacity = stock.getReferenceCapacityTons();
            if (capacity.compareTo(ZERO) <= 0) {
                scarcity = ONE;
            } else {
                BigDecimal occupancy = availableQuantity.divide(capacity, MathContext.DECIMAL64);
                scarcity = clamp(ONE.subtract(occupancy));
            }
        }

        BigDecimal margin = pricingProperties.getMinMargin()
                .add(pricingProperties.getMaxMargin().subtract(pricingProperties.getMinMargin()).multiply(scarcity))
                .setScale(4, RoundingMode.HALF_UP);

        BigDecimal salePrice = costPerTon.multiply(ONE.add(margin)).setScale(2, RoundingMode.HALF_UP);

        return new MarginCalculationResult(margin, scarcity.setScale(4, RoundingMode.HALF_UP), availableQuantity, salePrice);
    }

    private BigDecimal clamp(BigDecimal value) {
        if (value.compareTo(ZERO) < 0) {
            return ZERO;
        }
        if (value.compareTo(ONE) > 0) {
            return ONE;
        }
        return value;
    }
}
