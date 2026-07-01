package com.graintransport.scaleweighing.stock;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BranchGrainStockRepository extends JpaRepository<BranchGrainStock, UUID> {

    Optional<BranchGrainStock> findByBranch_IdAndGrainType_Id(UUID branchId, UUID grainTypeId);
}
