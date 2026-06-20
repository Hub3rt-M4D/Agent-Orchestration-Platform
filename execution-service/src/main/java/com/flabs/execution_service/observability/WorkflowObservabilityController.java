package com.flabs.execution_service.observability;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.execution_service.observability.WorkflowObservabilityModels.AgentObservabilityRow;
import com.flabs.execution_service.observability.WorkflowObservabilityModels.ExecutionObservabilityDetail;
import com.flabs.execution_service.observability.WorkflowObservabilityModels.ObservabilitySummary;
import com.flabs.execution_service.observability.WorkflowObservabilityModels.ToolObservabilityRow;
import com.flabs.execution_service.observability.WorkflowObservabilityModels.WorkflowObservabilityRow;

@RestController
@RequestMapping("/admin/observability")
public class WorkflowObservabilityController {

    private final WorkflowObservabilityService service;

    public WorkflowObservabilityController(WorkflowObservabilityService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public ObservabilitySummary summary(
            @RequestParam(defaultValue = "500") int limit,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ObservabilitySummary summary = service.summary(limit);
        return canAccessGrafana(role) ? summary : withoutLinks(summary);
    }

    @GetMapping("/workflows")
    public List<WorkflowObservabilityRow> workflows(@RequestParam(defaultValue = "500") int limit) {
        return service.workflows(limit);
    }

    @GetMapping("/agents")
    public List<AgentObservabilityRow> agents(@RequestParam(defaultValue = "500") int limit) {
        return service.agents(limit);
    }

    @GetMapping("/tools")
    public List<ToolObservabilityRow> tools(@RequestParam(defaultValue = "500") int limit) {
        return service.tools(limit);
    }

    @GetMapping("/executions/{executionId}")
    public ExecutionObservabilityDetail executionDetail(
            @PathVariable UUID executionId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            ExecutionObservabilityDetail detail = service.executionDetail(executionId);
            return canAccessGrafana(role) ? detail : withoutLinks(detail);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    private boolean canAccessGrafana(String role) {
        return "ROLE_ADMIN".equals(role);
    }

    private ObservabilitySummary withoutLinks(ObservabilitySummary summary) {
        return new ObservabilitySummary(
                summary.totalExecutions(),
                summary.runningExecutions(),
                summary.completedExecutions(),
                summary.failedExecutions(),
                summary.waitingHumanExecutions(),
                summary.successRate(),
                summary.failureRate(),
                summary.averageDurationMs(),
                summary.p95DurationMs(),
                summary.p99DurationMs(),
                summary.executionsLast24h(),
                summary.workflowsAffected(),
                summary.usersAffected(),
                summary.securityEvents(),
                summary.emptyFinalOutputs(),
                summary.statusCounts(),
                summary.topErrors(),
                summary.platformSignals(),
                List.of());
    }

    private ExecutionObservabilityDetail withoutLinks(ExecutionObservabilityDetail detail) {
        return new ExecutionObservabilityDetail(
                detail.executionId(),
                detail.workflowId(),
                detail.workflowName(),
                detail.workflowVersion(),
                detail.compiledWorkflowId(),
                detail.sourceHash(),
                detail.userId(),
                detail.sessionId(),
                detail.status(),
                detail.startedAt(),
                detail.endedAt(),
                detail.durationMs(),
                detail.finalOutputPreview(),
                detail.errorMessage(),
                detail.timeline(),
                detail.nodes(),
                detail.securityEvents(),
                detail.metrics(),
                List.of(),
                detail.compiledWorkflowSnapshot());
    }
}
