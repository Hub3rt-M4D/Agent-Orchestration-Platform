package com.flabs.execution_service.history;

import java.time.Instant;
import java.util.UUID;

import com.flabs.execution_service.model.WorkflowExecutionResult;

public record WorkflowExecutionDetail(
        UUID id,
        UUID workflowId,
        String workflowName,
        Integer workflowVersion,
        UUID compiledWorkflowId,
        String sourceHash,
        String userId,
        String sessionId,
        WorkflowExecutionStatus status,
        Instant startedAt,
        Instant endedAt,
        Long durationMs,
        String errorMessage,
        WorkflowExecutionResult result,
        Object compiledWorkflowSnapshot) {
}
