package com.graintransport.scaleweighing.reports.dto;

import com.graintransport.scaleweighing.weighing.Weighing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CostReportItem(
        UUID weighingId,
        String plate,
        String branchName,
        String grainTypeName,
        BigDecimal netWeightTons,
        BigDecimal costPerTon,
        BigDecimal totalCost,
        Instant weighingTimestamp
) {
    public static CostReportItem from(Weighing p) {
        return new CostReportItem(
                p.getId(), p.getPlate(), p.getBranch().getName(), p.getGrainType().getName(),
                p.getNetWeightTons(), p.getCostPerTon(), p.getTotalCost(), p.getWeighingTimestamp()
        );
    }
}
