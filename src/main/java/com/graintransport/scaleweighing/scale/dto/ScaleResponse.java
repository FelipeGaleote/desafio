package com.graintransport.scaleweighing.scale.dto;

import com.graintransport.scaleweighing.scale.Scale;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ScaleResponse(
        String id,
        UUID branchId,
        String branchName,
        String description,
        BigDecimal tareTons,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static ScaleResponse from(Scale scale) {
        return new ScaleResponse(
                scale.getId(),
                scale.getBranch().getId(),
                scale.getBranch().getName(),
                scale.getDescription(),
                scale.getTareTons(),
                scale.isActive(),
                scale.getCreatedAt(),
                scale.getUpdatedAt()
        );
    }
}
