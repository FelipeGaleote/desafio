package com.graintransport.scaleweighing.reports;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.common.dto.ReportFilter;
import com.graintransport.scaleweighing.weighing.Weighing;
import com.graintransport.scaleweighing.weighing.WeighingRepository;
import com.graintransport.scaleweighing.weighing.WeighingSpecifications;
import com.graintransport.scaleweighing.pricing.MarginCalculationService;
import com.graintransport.scaleweighing.pricing.dto.MarginCalculationResult;
import com.graintransport.scaleweighing.reports.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final WeighingRepository weighingRepository;
    private final MarginCalculationService marginCalculationService;

    public ReportService(WeighingRepository weighingRepository, MarginCalculationService marginCalculationService) {
        this.weighingRepository = weighingRepository;
        this.marginCalculationService = marginCalculationService;
    }

    public ReportResponse<WeighingReportItem> listWeighings(ReportFilter filter) {
        List<Weighing> all = findAll(filter);
        Page<WeighingReportItem> page = findPage(filter).map(WeighingReportItem::from);

        BigDecimal totalWeight = all.stream().map(Weighing::getNetWeightTons).reduce(BigDecimal.ZERO, BigDecimal::add);
        ReportSummary summary = new ReportSummary(all.size(), totalWeight, null, null, null);

        return new ReportResponse<>(PageResponse.of(page), summary);
    }

    public ReportResponse<CostReportItem> listCosts(ReportFilter filter) {
        List<Weighing> all = findAll(filter);
        Page<CostReportItem> page = findPage(filter).map(CostReportItem::from);

        BigDecimal totalWeight = all.stream().map(Weighing::getNetWeightTons).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCost = all.stream().map(Weighing::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        ReportSummary summary = new ReportSummary(all.size(), totalWeight, totalCost, null, null);

        return new ReportResponse<>(PageResponse.of(page), summary);
    }

    public ReportResponse<ProfitReportItem> listPotentialProfits(ReportFilter filter) {
        List<Weighing> all = findAll(filter);
        List<ProfitReportItem> allProfitItems = all.stream().map(this::toProfitItem).toList();

        Page<Weighing> weighingPage = findPage(filter);
        Page<ProfitReportItem> page = weighingPage.map(this::toProfitItem);

        BigDecimal totalWeight = all.stream().map(Weighing::getNetWeightTons).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCost = all.stream().map(Weighing::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRevenue = allProfitItems.stream().map(ProfitReportItem::potentialRevenueTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalProfit = allProfitItems.stream().map(ProfitReportItem::potentialProfitTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        ReportSummary summary = new ReportSummary(all.size(), totalWeight, totalCost, totalRevenue, totalProfit);

        return new ReportResponse<>(PageResponse.of(page), summary);
    }

    private ProfitReportItem toProfitItem(Weighing weighing) {
        MarginCalculationResult margin = marginCalculationService.calculateMargin(
                weighing.getBranch().getId(), weighing.getGrainType().getId(), weighing.getCostPerTon());

        BigDecimal potentialRevenue = margin.salePricePerTon().multiply(weighing.getNetWeightTons());
        BigDecimal potentialProfit = potentialRevenue.subtract(weighing.getTotalCost());

        return new ProfitReportItem(
                weighing.getId(), weighing.getPlate(), weighing.getBranch().getName(), weighing.getGrainType().getName(),
                weighing.getNetWeightTons(), weighing.getCostPerTon(), weighing.getTotalCost(),
                margin.margin(), margin.salePricePerTon(), potentialRevenue, potentialProfit,
                weighing.getWeighingTimestamp()
        );
    }

    private List<Weighing> findAll(ReportFilter filter) {
        Specification<Weighing> spec = WeighingSpecifications.fromFilter(filter);
        return weighingRepository.findAll(spec);
    }

    private Page<Weighing> findPage(ReportFilter filter) {
        Specification<Weighing> spec = WeighingSpecifications.fromFilter(filter);
        return weighingRepository.findAll(spec, PageRequest.of(filter.resolvedPage(), filter.resolvedSize()));
    }
}
