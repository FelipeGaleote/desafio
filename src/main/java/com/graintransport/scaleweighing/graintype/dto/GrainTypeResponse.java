package com.graintransport.scaleweighing.graintype.dto;

import com.graintransport.scaleweighing.graintype.GrainType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GrainTypeResponse(
        UUID id,
        String name,
        String code,
        BigDecimal costPerTon,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static GrainTypeResponse from(GrainType grainType) {
        return new GrainTypeResponse(
                grainType.getId(),
                grainType.getName(),
                grainType.getCode(),
                grainType.getCostPerTon(),
                grainType.isActive(),
                grainType.getCreatedAt(),
                grainType.getUpdatedAt()
        );
    }
}
