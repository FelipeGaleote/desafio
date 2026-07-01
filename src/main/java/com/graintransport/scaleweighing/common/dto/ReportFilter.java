package com.graintransport.scaleweighing.common.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ReportFilter(
        UUID branchId,
        UUID truckId,
        UUID grainTypeId,
        LocalDate dateFrom,
        LocalDate dateTo,
        Integer page,
        Integer size
) {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 200;

    public int resolvedPage() {
        return page == null || page < 0 ? 0 : page;
    }

    public int resolvedSize() {
        if (size == null || size <= 0) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }
}
