package com.flabs.execution_service.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.service.WorkflowExecutionService;

@RestController
@RequestMapping("/execute/workflow")
public class WorkflowExecutionController {
    
    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowExecutionController(WorkflowExecutionService workflowExecutionService) {
        this.workflowExecutionService = workflowExecutionService;
    }

    @PostMapping("/{workflowId}")
    public WorkflowExecutionResult executeWorkflow(
            @PathVariable UUID workflowId,
            @RequestBody WorkflowExecutionRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "X-User-Department", required = false) String userDepartment) {
        applyUserHeaders(request, userId, userRole, userDepartment);
        return workflowExecutionService.execute(workflowId, request);
    }

    private void applyUserHeaders(
            WorkflowExecutionRequest request,
            String userId,
            String userRole,
            String userDepartment) {
        if (request == null) {
            return;
        }
        if ((request.getUserId() == null || request.getUserId().isBlank())
                && userId != null && !userId.isBlank()) {
            request.setUserId(userId);
        }
        Map<String, Object> state = new LinkedHashMap<>(request.getInitialState());
        putIfPresent(state, "__user.id", userId);
        putIfPresent(state, "__user.role", userRole);
        putIfPresent(state, "__user.department", userDepartment);
        request.setInitialState(state);
    }

    private void putIfPresent(Map<String, Object> state, String key, String value) {
        if (value != null && !value.isBlank()) {
            state.put(key, value);
        }
    }
}
