package com.flabs.workflow_service.llm;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LlmModelRequest(
        @NotBlank @Size(max = 140) String name,
        @NotNull LlmProvider provider,
        @NotBlank @Size(max = 180) String providerModel,
        @Size(max = 600) String description,
        @Min(1) @Max(10_000_000) Integer contextWindow,
        @Min(1) @Max(10_000_000) Integer maxOutputTokens,
        Boolean supportsTools,
        Boolean supportsJson,
        LlmModelStatus status,
        UUID createdBy) {
}
