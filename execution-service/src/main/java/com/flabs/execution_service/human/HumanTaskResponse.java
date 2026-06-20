package com.flabs.execution_service.human;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record HumanTaskResponse(
        UUID id,
        UUID workflowId,
        UUID nodeId,
        String userId,
        String sessionId,
        String outputKey,
        String prompt,
        String answerType,
        Map<String, Object> answerOptions,
        Map<String, Object> defaultAnswer,
        Object response,
        String timeoutAction,
        HumanTaskStatus status,
        Instant createdAt,
        Instant expiresAt,
        Instant completedAt) {
}
