package com.flabs.execution_service.history;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/executions")
public class WorkflowExecutionHistoryController {

    private final WorkflowExecutionHistoryService historyService;

    public WorkflowExecutionHistoryController(WorkflowExecutionHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public List<WorkflowExecutionSummary> list(
            @RequestParam(required = false) UUID workflowId,
            @RequestParam(required = false) String userId,
            @RequestParam(defaultValue = "100") int limit) {
        return historyService.list(workflowId, userId, limit);
    }

    @GetMapping("/{executionId}")
    public WorkflowExecutionDetail detail(@PathVariable UUID executionId) {
        try {
            return historyService.detail(executionId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }
}
