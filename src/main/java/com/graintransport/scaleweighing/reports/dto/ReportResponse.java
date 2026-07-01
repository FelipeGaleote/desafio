package com.graintransport.scaleweighing.reports.dto;

import com.graintransport.scaleweighing.common.dto.PageResponse;

public record ReportResponse<T>(
        PageResponse<T> page,
        ReportSummary summary
) {
}
