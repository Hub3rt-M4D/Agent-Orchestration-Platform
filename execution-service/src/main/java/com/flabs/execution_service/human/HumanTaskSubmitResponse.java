package com.flabs.execution_service.human;

import com.flabs.execution_service.model.WorkflowExecutionResult;

public record HumanTaskSubmitResponse(
        HumanTaskResponse task,
        WorkflowExecutionResult resumeResult) {
}
