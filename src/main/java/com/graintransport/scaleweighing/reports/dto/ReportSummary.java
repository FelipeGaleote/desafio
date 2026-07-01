package com.graintransport.scaleweighing.reports.dto;

import java.math.BigDecimal;

public record ReportSummary(
        long totalWeighings,
        BigDecimal totalNetWeightTons,
        BigDecimal totalCost,
        BigDecimal totalPotentialRevenue,
        BigDecimal totalPotentialProfit
) {
}
