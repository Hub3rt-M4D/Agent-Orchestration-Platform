package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

public interface HumanInputExecutor {

    HumanInputResult requestInput(HumanInputRequest request) throws Exception;

    record HumanInputRequest(
            UUID workflowId,
            UUID nodeId,
            String outputKey,
            String userId,
            String sessionId,
            Map<String, Object> state,
            String prompt,
            String answerType,
            Map<String, Object> answerOptions,
            Duration timeout,
            String timeoutAction,
            Map<String, Object> defaultAnswer,
            String assignedRole,
            UUID assignedUserId) {
    }

    record HumanInputResult(
            boolean success,
            Object answer,
            String errorMessage,
            long durationMillis,
            Map<String, Object> metadata) {
    }
}
