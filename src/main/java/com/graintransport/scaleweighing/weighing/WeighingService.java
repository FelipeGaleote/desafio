package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.scale.ScaleService;
import com.graintransport.scaleweighing.common.dto.ReportFilter;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.stock.BranchGrainStockService;
import com.graintransport.scaleweighing.transaction.TransportTransaction;
import com.graintransport.scaleweighing.transaction.TransportTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Service
public class WeighingService {

    private static final Logger log = LoggerFactory.getLogger(WeighingService.class);
    private static final BigDecimal KG_PER_TON = BigDecimal.valueOf(1000);

    private final WeighingRepository weighingRepository;
    private final TransportTransactionService transportTransactionService;
    private final ScaleService scaleService;
    private final BranchGrainStockService branchGrainStockService;

    public WeighingService(WeighingRepository weighingRepository,
                           TransportTransactionService transportTransactionService,
                           ScaleService scaleService,
                           BranchGrainStockService branchGrainStockService) {
        this.weighingRepository = weighingRepository;
        this.transportTransactionService = transportTransactionService;
        this.scaleService = scaleService;
        this.branchGrainStockService = branchGrainStockService;
    }

    /**
     * Persists a stabilized weighing. Called by the stabilization engine (outside any
     * transactional context) once the reading window converges. Takes only identifiers
     * and looks up entities within this transaction to avoid re-attaching detached
     * entities. Idempotent: if the transaction already has a weighing (race between
     * threads or reprocessing), the unique constraint violation is absorbed as a no-op.
     */
    @Transactional
    public void persistStabilized(String scaleId, UUID transportTransactionId, BigDecimal grossWeightKg, Instant weighingTimestamp) {
        if (weighingRepository.existsByTransportTransaction_Id(transportTransactionId)) {
            log.warn("Weighing already exists for transaction {}, ignoring duplicate persistence attempt", transportTransactionId);
            return;
        }

        Scale scale = scaleService.getById(scaleId);
        TransportTransaction transaction = transportTransactionService.getById(transportTransactionId);

        BigDecimal grossWeightTons = grossWeightKg.divide(KG_PER_TON, MathContext.DECIMAL64).setScale(3, RoundingMode.HALF_UP);
        BigDecimal tare = transaction.getTruck().getTareTons().add(scale.getTareTons());

        Weighing weighing = new Weighing(
                transaction,
                scale,
                transaction.getTruck(),
                transaction.getGrainType(),
                scale.getBranch(),
                transaction.getTruck().getPlate(),
                grossWeightTons,
                tare,
                transaction.getGrainType().getCostPerTon(),
                weighingTimestamp
        );

        try {
            weighingRepository.saveAndFlush(weighing);
        } catch (DataIntegrityViolationException e) {
            log.warn("Race condition detected while persisting weighing for transaction {}, ignoring duplicate", transaction.getId());
            return;
        }

        transportTransactionService.complete(transaction.getId());
        branchGrainStockService.incrementStock(scale.getBranch(), transaction.getGrainType(), weighing.getNetWeightTons());

        log.info("Stabilized weighing persisted: scale={}, plate={}, netWeight={}t", scale.getId(), weighing.getPlate(), weighing.getNetWeightTons());
    }

    @Transactional(readOnly = true)
    public Weighing getById(UUID id) {
        return weighingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Weighing not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Weighing> list(ReportFilter filter) {
        Specification<Weighing> spec = WeighingSpecifications.fromFilter(filter);
        return weighingRepository.findAll(spec, PageRequest.of(filter.resolvedPage(), filter.resolvedSize()));
    }
}
