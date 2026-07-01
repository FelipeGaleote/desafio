package com.graintransport.scaleweighing.truck.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record TruckRequest(
        @NotBlank String plate,
        @NotBlank String model,
        @NotNull @PositiveOrZero BigDecimal tareTons
) {
}
