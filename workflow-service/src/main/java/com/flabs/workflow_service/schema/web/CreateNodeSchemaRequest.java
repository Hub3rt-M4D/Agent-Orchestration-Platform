package com.flabs.workflow_service.schema.web;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;

public record CreateNodeSchemaRequest(
        @NotBlank String department,
        @NotBlank String name,
        String description,
        @NotBlank String frontendType,
        Map<String, Object> nodeData) {
}
