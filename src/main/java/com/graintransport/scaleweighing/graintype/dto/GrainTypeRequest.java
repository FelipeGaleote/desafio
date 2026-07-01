package com.graintransport.scaleweighing.graintype.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record GrainTypeRequest(
        @NotBlank String name,
        @NotBlank String code,
        @NotNull @Positive BigDecimal costPerTon
) {
}
