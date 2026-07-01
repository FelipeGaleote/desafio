package com.graintransport.scaleweighing.pricing.dto;

import java.math.BigDecimal;

public record MarginCalculationResult(
        BigDecimal margin,
        BigDecimal scarcity,
        BigDecimal availableQuantityTons,
        BigDecimal salePricePerTon
) {
}
