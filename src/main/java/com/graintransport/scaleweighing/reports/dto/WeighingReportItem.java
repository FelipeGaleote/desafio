package com.graintransport.scaleweighing.reports.dto;

import com.graintransport.scaleweighing.weighing.Weighing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WeighingReportItem(
        UUID weighingId,
        String plate,
        String branchName,
        String grainTypeName,
        BigDecimal netWeightTons,
        Instant weighingTimestamp
) {
    public static WeighingReportItem from(Weighing p) {
        return new WeighingReportItem(
                p.getId(), p.getPlate(), p.getBranch().getName(), p.getGrainType().getName(),
                p.getNetWeightTons(), p.getWeighingTimestamp()
        );
    }
}
