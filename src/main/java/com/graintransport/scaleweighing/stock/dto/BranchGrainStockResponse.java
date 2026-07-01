package com.graintransport.scaleweighing.stock.dto;

import com.graintransport.scaleweighing.stock.BranchGrainStock;

import java.math.BigDecimal;
import java.util.UUID;

public record BranchGrainStockResponse(
        UUID id,
        UUID branchId,
        String branchName,
        UUID grainTypeId,
        String grainTypeName,
        BigDecimal availableQuantityTons,
        BigDecimal referenceCapacityTons
) {
    public static BranchGrainStockResponse from(BranchGrainStock stock) {
        return new BranchGrainStockResponse(
                stock.getId(),
                stock.getBranch().getId(),
                stock.getBranch().getName(),
                stock.getGrainType().getId(),
                stock.getGrainType().getName(),
                stock.getAvailableQuantityTons(),
                stock.getReferenceCapacityTons()
        );
    }
}
