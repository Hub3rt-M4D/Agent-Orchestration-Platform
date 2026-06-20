package com.flabs.execution_service.history;

import java.time.Instant;
import java.util.UUID;

public record WorkflowExecutionSummary(
        UUID id,
        UUID workflowId,
        String workflowName,
        Integer workflowVersion,
        String userId,
        String sessionId,
        WorkflowExecutionStatus status,
        Instant startedAt,
        Instant endedAt,
        Long durationMs,
        String finalOutputPreview,
        String errorMessage) {
}
