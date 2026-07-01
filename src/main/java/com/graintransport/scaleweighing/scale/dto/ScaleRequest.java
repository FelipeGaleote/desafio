package com.graintransport.scaleweighing.scale.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record ScaleRequest(
        @NotBlank String id,
        @NotNull UUID branchId,
        @NotBlank String description,
        @NotNull @PositiveOrZero BigDecimal tareTons
) {
}
