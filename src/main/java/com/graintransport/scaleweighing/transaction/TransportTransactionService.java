package com.graintransport.scaleweighing.transaction;

import com.graintransport.scaleweighing.truck.Truck;
import com.graintransport.scaleweighing.truck.TruckRepository;
import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.branch.BranchRepository;
import com.graintransport.scaleweighing.graintype.GrainType;
import com.graintransport.scaleweighing.graintype.GrainTypeRepository;
import com.graintransport.scaleweighing.transaction.dto.TransportTransactionRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class TransportTransactionService {

    private static final List<TransactionStatus> OPEN_STATUSES = List.of(TransactionStatus.OPEN, TransactionStatus.AWAITING_WEIGHING);

    private final TransportTransactionRepository transactionRepository;
    private final TruckRepository truckRepository;
    private final GrainTypeRepository grainTypeRepository;
    private final BranchRepository branchRepository;

    public TransportTransactionService(TransportTransactionRepository transactionRepository,
                                       TruckRepository truckRepository,
                                       GrainTypeRepository grainTypeRepository,
                                       BranchRepository branchRepository) {
        this.transactionRepository = transactionRepository;
        this.truckRepository = truckRepository;
        this.grainTypeRepository = grainTypeRepository;
        this.branchRepository = branchRepository;
    }

    public TransportTransaction create(TransportTransactionRequest request) {
        Truck truck = truckRepository.findById(request.truckId())
                .orElseThrow(() -> new ResourceNotFoundException("Truck not found: " + request.truckId()));

        if (transactionRepository.existsByTruck_IdAndStatusIn(truck.getId(), OPEN_STATUSES)) {
            throw new BusinessRuleException("Truck " + truck.getPlate() + " already has an open transport transaction");
        }

        GrainType grainType = grainTypeRepository.findById(request.grainTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Grain type not found: " + request.grainTypeId()));
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + request.branchId()));

        TransportTransaction transaction = new TransportTransaction(truck, grainType, branch);
        return transactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public TransportTransaction getById(UUID id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transport transaction not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<TransportTransaction> list(Pageable pageable) {
        return transactionRepository.findAll(pageable);
    }

    public TransportTransaction cancel(UUID id) {
        TransportTransaction transaction = getById(id);
        if (transaction.getStatus() == TransactionStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot cancel a transaction that has already been completed");
        }
        transaction.cancel();
        return transaction;
    }

    /**
     * Used by the stabilization engine to correlate a scale reading to the truck's open transaction by plate.
     */
    @Transactional(readOnly = true)
    public Optional<TransportTransaction> findOpenTransactionByPlate(String plate) {
        return transactionRepository.findFirstByTruck_PlateAndStatusIn(plate, OPEN_STATUSES);
    }

    public void complete(UUID id) {
        TransportTransaction transaction = getById(id);
        transaction.complete();
    }
}
