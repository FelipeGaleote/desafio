package com.graintransport.scaleweighing.stock.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record BranchGrainStockRequest(
        @NotNull UUID branchId,
        @NotNull UUID grainTypeId,
        @NotNull @PositiveOrZero BigDecimal availableQuantityTons,
        @NotNull @Positive BigDecimal referenceCapacityTons
) {
}
