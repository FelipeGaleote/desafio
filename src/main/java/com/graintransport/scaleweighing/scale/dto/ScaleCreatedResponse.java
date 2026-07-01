package com.graintransport.scaleweighing.scale.dto;

public record ScaleCreatedResponse(
        ScaleResponse scale,
        String apiKey
) {
}
