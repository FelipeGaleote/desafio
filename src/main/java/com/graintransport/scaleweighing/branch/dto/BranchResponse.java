package com.graintransport.scaleweighing.branch.dto;

import com.graintransport.scaleweighing.branch.Branch;

import java.time.Instant;
import java.util.UUID;

public record BranchResponse(
        UUID id,
        String name,
        String code,
        String city,
        String state,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static BranchResponse from(Branch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getName(),
                branch.getCode(),
                branch.getCity(),
                branch.getState(),
                branch.isActive(),
                branch.getCreatedAt(),
                branch.getUpdatedAt()
        );
    }
}
