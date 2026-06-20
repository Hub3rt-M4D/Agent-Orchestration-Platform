package com.flabs.workflow_service.llm;

import java.time.LocalDateTime;
import java.util.UUID;

public record LlmModelResponse(
        UUID id,
        String name,
        LlmProvider provider,
        String providerModel,
        String description,
        Integer contextWindow,
        Integer maxOutputTokens,
        boolean supportsTools,
        boolean supportsJson,
        LlmModelStatus status,
        UUID createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    static LlmModelResponse from(LlmModelEntity entity) {
        return new LlmModelResponse(
                entity.getId(),
                entity.getName(),
                entity.getProvider(),
                entity.getProviderModel(),
                entity.getDescription(),
                entity.getContextWindow(),
                entity.getMaxOutputTokens(),
                Boolean.TRUE.equals(entity.getSupportsTools()),
                Boolean.TRUE.equals(entity.getSupportsJson()),
                entity.getStatus(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
