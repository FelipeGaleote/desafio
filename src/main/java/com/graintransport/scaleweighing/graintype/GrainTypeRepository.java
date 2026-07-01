package com.graintransport.scaleweighing.graintype;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GrainTypeRepository extends JpaRepository<GrainType, UUID> {

    boolean existsByCode(String code);
}
