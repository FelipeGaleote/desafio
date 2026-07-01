package com.graintransport.scaleweighing.transaction.dto;

import com.graintransport.scaleweighing.transaction.TransactionStatus;
import com.graintransport.scaleweighing.transaction.TransportTransaction;

import java.time.Instant;
import java.util.UUID;

public record TransportTransactionResponse(
        UUID id,
        UUID truckId,
        String truckPlate,
        UUID grainTypeId,
        String grainTypeName,
        UUID branchId,
        String branchName,
        TransactionStatus status,
        Instant startDate,
        Instant endDate
) {
    public static TransportTransactionResponse from(TransportTransaction t) {
        return new TransportTransactionResponse(
                t.getId(),
                t.getTruck().getId(),
                t.getTruck().getPlate(),
                t.getGrainType().getId(),
                t.getGrainType().getName(),
                t.getBranch().getId(),
                t.getBranch().getName(),
                t.getStatus(),
                t.getStartDate(),
                t.getEndDate()
        );
    }
}
