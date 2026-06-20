package com.flabs.execution_service.runtime.executor;

import java.util.Map;
import java.util.UUID;

public interface DecisionEvaluator {

    DecisionResult evaluate(DecisionRequest request) throws Exception;

    record DecisionRequest(
            UUID nodeId,
            String expression,
            String mode,
            Map<String, Object> state) {
    }

    record DecisionResult(
            boolean matched,
            String selectedRoute,
            Object value,
            String errorMessage) {
    }
}
