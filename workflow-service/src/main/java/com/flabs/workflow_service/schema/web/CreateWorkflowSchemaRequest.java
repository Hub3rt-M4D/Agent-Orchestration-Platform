package com.flabs.workflow_service.schema.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateWorkflowSchemaRequest(
        @NotBlank String department,
        @NotBlank String name,
        String description,
        @NotNull UUID workflowId) {
}
