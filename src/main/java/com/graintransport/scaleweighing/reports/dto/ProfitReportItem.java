package com.graintransport.scaleweighing.reports.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProfitReportItem(
        UUID weighingId,
        String plate,
        String branchName,
        String grainTypeName,
        BigDecimal netWeightTons,
        BigDecimal costPerTon,
        BigDecimal totalCost,
        BigDecimal appliedMarginPercentage,
        BigDecimal salePricePerTon,
        BigDecimal potentialRevenueTotal,
        BigDecimal potentialProfitTotal,
        Instant weighingTimestamp
) {
}
