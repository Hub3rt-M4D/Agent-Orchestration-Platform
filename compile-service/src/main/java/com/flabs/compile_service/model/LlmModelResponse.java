package com.flabs.compile_service.model;

import java.util.UUID;

public record LlmModelResponse(
        UUID id,
        String name,
        String provider,
        String providerModel,
        String description,
        Integer contextWindow,
        Integer maxOutputTokens,
        boolean supportsTools,
        boolean supportsJson,
        String status) {
}
