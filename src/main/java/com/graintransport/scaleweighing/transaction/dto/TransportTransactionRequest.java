package com.graintransport.scaleweighing.transaction.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TransportTransactionRequest(
        @NotNull UUID truckId,
        @NotNull UUID grainTypeId,
        @NotNull UUID branchId
) {
}
