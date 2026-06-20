package com.flabs.execution_service.human;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.service.WorkflowExecutionService;

@RestController
@RequestMapping("/human-tasks")
public class HumanTaskController {

    private final HumanTaskService humanTaskService;
    private final WorkflowExecutionService workflowExecutionService;

    public HumanTaskController(
            HumanTaskService humanTaskService,
            WorkflowExecutionService workflowExecutionService) {
        this.humanTaskService = humanTaskService;
        this.workflowExecutionService = workflowExecutionService;
    }

    @GetMapping
    public List<HumanTaskResponse> list(
            @RequestParam String userId,
            @RequestParam(required = false) HumanTaskStatus status) {
        return humanTaskService.listForUser(userId, status);
    }

    @PostMapping("/{taskId}/respond")
    public HumanTaskSubmitResponse respond(
            @PathVariable UUID taskId,
            @RequestBody HumanTaskRespondRequest request) {
        HumanTaskEntity completed;
        try {
            completed = humanTaskService.complete(
                    taskId,
                    request.getUserId(),
                    request.getAnswer());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }

        WorkflowExecutionResult resumeResult = null;
        if (request.isResume() && completed.getWorkflowId() != null) {
            WorkflowExecutionRequest executionRequest = new WorkflowExecutionRequest();
            executionRequest.setUserId(completed.getUserId());
            executionRequest.setSessionId(completed.getSessionId());
            executionRequest.setUserMessage("");
            Map<String, Object> state = humanTaskService.resumeState(completed);
            executionRequest.setInitialState(state);
            resumeResult = workflowExecutionService.execute(completed.getWorkflowId(), executionRequest);
        }

        return new HumanTaskSubmitResponse(
                humanTaskService.toResponse(completed),
                resumeResult);
    }
}
