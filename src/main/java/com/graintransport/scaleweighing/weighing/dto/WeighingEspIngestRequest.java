package com.graintransport.scaleweighing.weighing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record WeighingEspIngestRequest(
        @NotBlank String id,
        @NotBlank String plate,
        @NotNull @PositiveOrZero BigDecimal weight
) {
}
