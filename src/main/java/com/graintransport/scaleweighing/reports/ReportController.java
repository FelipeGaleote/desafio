package com.graintransport.scaleweighing.reports;

import com.graintransport.scaleweighing.common.dto.ReportFilter;
import com.graintransport.scaleweighing.reports.dto.CostReportItem;
import com.graintransport.scaleweighing.reports.dto.ProfitReportItem;
import com.graintransport.scaleweighing.reports.dto.ReportResponse;
import com.graintransport.scaleweighing.reports.dto.WeighingReportItem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/weighings")
    public ReportResponse<WeighingReportItem> weighings(@ModelAttribute ReportFilter filter) {
        return reportService.listWeighings(filter);
    }

    @GetMapping("/costs")
    public ReportResponse<CostReportItem> costs(@ModelAttribute ReportFilter filter) {
        return reportService.listCosts(filter);
    }

    @GetMapping("/potential-profits")
    public ReportResponse<ProfitReportItem> potentialProfits(@ModelAttribute ReportFilter filter) {
        return reportService.listPotentialProfits(filter);
    }
}
