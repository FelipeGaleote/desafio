package com.graintransport.scaleweighing.truck.dto;

import com.graintransport.scaleweighing.truck.Truck;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TruckResponse(
        UUID id,
        String plate,
        String model,
        BigDecimal tareTons,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static TruckResponse from(Truck truck) {
        return new TruckResponse(
                truck.getId(),
                truck.getPlate(),
                truck.getModel(),
                truck.getTareTons(),
                truck.isActive(),
                truck.getCreatedAt(),
                truck.getUpdatedAt()
        );
    }
}
