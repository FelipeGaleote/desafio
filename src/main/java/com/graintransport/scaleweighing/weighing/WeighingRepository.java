package com.graintransport.scaleweighing.weighing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface WeighingRepository extends JpaRepository<Weighing, UUID>, JpaSpecificationExecutor<Weighing> {

    boolean existsByTransportTransaction_Id(UUID transportTransactionId);
}
