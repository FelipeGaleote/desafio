package com.graintransport.scaleweighing.weighing.dto;

import com.graintransport.scaleweighing.weighing.Weighing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WeighingResponse(
        UUID id,
        UUID transportTransactionId,
        String scaleId,
        UUID truckId,
        String plate,
        UUID grainTypeId,
        String grainTypeName,
        UUID branchId,
        String branchName,
        BigDecimal stabilizedGrossWeightTons,
        BigDecimal tareTons,
        BigDecimal netWeightTons,
        BigDecimal costPerTon,
        BigDecimal totalCost,
        Instant weighingTimestamp
) {
    public static WeighingResponse from(Weighing p) {
        return new WeighingResponse(
                p.getId(),
                p.getTransportTransaction().getId(),
                p.getScale().getId(),
                p.getTruck().getId(),
                p.getPlate(),
                p.getGrainType().getId(),
                p.getGrainType().getName(),
                p.getBranch().getId(),
                p.getBranch().getName(),
                p.getStabilizedGrossWeightTons(),
                p.getTareTons(),
                p.getNetWeightTons(),
                p.getCostPerTon(),
                p.getTotalCost(),
                p.getWeighingTimestamp()
        );
    }
}
