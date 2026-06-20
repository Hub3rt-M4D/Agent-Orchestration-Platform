package com.flabs.execution_service.observability;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.flabs.execution_service.history.WorkflowExecutionStatus;
import com.flabs.execution_service.model.WorkflowExecutionResult;

public final class WorkflowObservabilityModels {

    private WorkflowObservabilityModels() {
    }

    public record MetricValue(
            String label,
            double value,
            String unit,
            String trend) {
    }

    public record StatusCount(
            WorkflowExecutionStatus status,
            long count) {
    }

    public record ErrorCount(
            String errorType,
            long count) {
    }

    public record ObservabilityLink(
            String label,
            String kind,
            String url) {
    }

    public record ObservabilitySummary(
            long totalExecutions,
            long runningExecutions,
            long completedExecutions,
            long failedExecutions,
            long waitingHumanExecutions,
            double successRate,
            double failureRate,
            double averageDurationMs,
            double p95DurationMs,
            double p99DurationMs,
            long executionsLast24h,
            long workflowsAffected,
            long usersAffected,
            long securityEvents,
            long emptyFinalOutputs,
            List<StatusCount> statusCounts,
            List<ErrorCount> topErrors,
            List<MetricValue> platformSignals,
            List<ObservabilityLink> links) {
    }

    public record WorkflowObservabilityRow(
            UUID workflowId,
            String workflowName,
            int latestVersion,
            long totalExecutions,
            long completedExecutions,
            long failedExecutions,
            long waitingHumanExecutions,
            double successRate,
            double failureRate,
            double averageDurationMs,
            double p95DurationMs,
            double p99DurationMs,
            Instant latestStartedAt,
            WorkflowExecutionStatus latestStatus,
            long usersAffected,
            long securityEvents,
            String latestError) {
    }

    public record AgentObservabilityRow(
            String nodeType,
            String agentType,
            String model,
            long invocations,
            long successfulExecutions,
            long failedExecutions,
            double averageDurationMs,
            double p95DurationMs,
            double p99DurationMs,
            long emptyResponses,
            long securityEvents,
            long toolCalls) {
    }

    public record ToolObservabilityRow(
            String toolType,
            String toolName,
            String application,
            long calls,
            long successfulCalls,
            long failedCalls,
            double averageDurationMs,
            double p95DurationMs,
            long workflowsAffected,
            long agentsAffected,
            String latestError) {
    }

    public record TimelineEvent(
            String type,
            Instant timestamp,
            Long durationMs,
            String status,
            String service,
            String nodeId,
            String nodeName,
            String nodeType,
            String agentType,
            String message) {
    }

    public record NodeMetric(
            String nodeId,
            String nodeName,
            String nodeType,
            String agentType,
            String model,
            String status,
            Long durationMs,
            String outputKey,
            String outputPreview,
            String errorType,
            int stepCount,
            int envelopeCount,
            int toolCallsCount) {
    }

    public record ExecutionObservabilityDetail(
            UUID executionId,
            UUID workflowId,
            String workflowName,
            Integer workflowVersion,
            String compiledWorkflowId,
            String sourceHash,
            String userId,
            String sessionId,
            WorkflowExecutionStatus status,
            Instant startedAt,
            Instant endedAt,
            Long durationMs,
            String finalOutputPreview,
            String errorMessage,
            List<TimelineEvent> timeline,
            List<NodeMetric> nodes,
            List<WorkflowExecutionResult.SecurityEvent> securityEvents,
            Map<String, Object> metrics,
            List<ObservabilityLink> links,
            Object compiledWorkflowSnapshot) {
    }
}
