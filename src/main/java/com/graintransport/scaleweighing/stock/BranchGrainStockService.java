package com.graintransport.scaleweighing.stock;

import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.stock.dto.BranchGrainStockRequest;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.branch.BranchRepository;
import com.graintransport.scaleweighing.graintype.GrainType;
import com.graintransport.scaleweighing.graintype.GrainTypeRepository;
import com.graintransport.scaleweighing.pricing.PricingProperties;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional
public class BranchGrainStockService {

    private final BranchGrainStockRepository stockRepository;
    private final BranchRepository branchRepository;
    private final GrainTypeRepository grainTypeRepository;
    private final PricingProperties pricingProperties;

    public BranchGrainStockService(BranchGrainStockRepository stockRepository,
                                     BranchRepository branchRepository,
                                     GrainTypeRepository grainTypeRepository,
                                     PricingProperties pricingProperties) {
        this.stockRepository = stockRepository;
        this.branchRepository = branchRepository;
        this.grainTypeRepository = grainTypeRepository;
        this.pricingProperties = pricingProperties;
    }

    public BranchGrainStock create(BranchGrainStockRequest request) {
        if (stockRepository.findByBranch_IdAndGrainType_Id(request.branchId(), request.grainTypeId()).isPresent()) {
            throw new BusinessRuleException("A stock record already exists for this branch and grain type");
        }
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + request.branchId()));
        GrainType grainType = grainTypeRepository.findById(request.grainTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Grain type not found: " + request.grainTypeId()));

        BranchGrainStock stock = new BranchGrainStock(branch, grainType,
                request.availableQuantityTons(), request.referenceCapacityTons());
        return stockRepository.save(stock);
    }

    @Transactional(readOnly = true)
    public Page<BranchGrainStock> list(Pageable pageable) {
        return stockRepository.findAll(pageable);
    }

    public BranchGrainStock update(UUID id, BranchGrainStockRequest request) {
        BranchGrainStock stock = stockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock record not found: " + id));
        stock.setAvailableQuantityTons(request.availableQuantityTons());
        stock.setReferenceCapacityTons(request.referenceCapacityTons());
        return stock;
    }

    /**
     * Used by weighing persistence to increment stock after unloading. If no stock
     * record exists yet for the branch+grain type, creates one using the configured
     * default reference capacity — NOT the received quantity itself. Using the first
     * load as the capacity would make the branch look "full" (100% occupancy) right
     * after the very delivery that relieved a scarcity (stock was zero beforehand),
     * incorrectly collapsing the margin to the minimum for that load.
     */
    public void incrementStock(Branch branch, GrainType grainType, BigDecimal quantityTons) {
        BranchGrainStock stock = stockRepository.findByBranch_IdAndGrainType_Id(branch.getId(), grainType.getId())
                .orElseGet(() -> stockRepository.save(
                        new BranchGrainStock(branch, grainType, BigDecimal.ZERO, pricingProperties.getDefaultReferenceCapacityTons())));
        stock.increment(quantityTons);
    }
}
