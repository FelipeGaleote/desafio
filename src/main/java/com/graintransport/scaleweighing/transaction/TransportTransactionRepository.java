package com.graintransport.scaleweighing.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransportTransactionRepository extends JpaRepository<TransportTransaction, UUID> {

    Optional<TransportTransaction> findFirstByTruck_PlateAndStatusIn(String plate, List<TransactionStatus> status);

    boolean existsByTruck_IdAndStatusIn(UUID truckId, List<TransactionStatus> status);
}
