package com.flabs.workflow_service.llm;

import jakarta.validation.constraints.NotNull;

public record LlmModelStatusRequest(@NotNull LlmModelStatus status) {
}
