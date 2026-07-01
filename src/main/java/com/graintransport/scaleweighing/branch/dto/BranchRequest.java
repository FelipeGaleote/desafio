package com.graintransport.scaleweighing.branch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BranchRequest(
        @NotBlank String name,
        @NotBlank String code,
        @NotBlank String city,
        @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$", message = "state must have 2 letters") @Size(min = 2, max = 2) String state
) {
}
