package com.flabs.workflow_service.schema.web;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkflowSchemaResponse(
        UUID id,
        String department,
        String name,
        String description,
        UUID workflowId,
        LocalDateTime createdAt) {
}
