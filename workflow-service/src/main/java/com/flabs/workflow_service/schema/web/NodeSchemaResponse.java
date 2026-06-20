package com.flabs.workflow_service.schema.web;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public record NodeSchemaResponse(
        UUID id,
        String department,
        String name,
        String description,
        String frontendType,
        Map<String, Object> nodeData,
        LocalDateTime createdAt) {
}
