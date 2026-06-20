package com.flabs.execution_service.observability;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionEnvelope;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionStep;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.tracing.Tracer;

@Component
public class WorkflowTelemetryRecorder {

    private static final String UNKNOWN = "unknown";

    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    public WorkflowTelemetryRecorder(MeterRegistry meterRegistry, ObjectProvider<Tracer> tracer) {
        this.meterRegistry = meterRegistry;
        this.tracer = tracer.getIfAvailable();
    }

    public void tagCurrentSpan(
            String executionId,
            String workflowId,
            String workflowVersion,
            String userId,
            String sessionId) {
        if (tracer == null) {
            return;
        }
        var span = tracer.currentSpan();
        if (span == null) {
            return;
        }
        tag(span, "execution.id", executionId);
        tag(span, "workflow.id", workflowId);
        tag(span, "workflow.version", workflowVersion);
        tag(span, "user.id", userId);
        tag(span, "session.id", sessionId);
    }

    public void recordWorkflowSuccess(
            CompiledWorkflow workflow,
            WorkflowExecutionResult result,
            long durationMs) {
        recordWorkflowOutcome(workflow, result, durationMs, "completed", "none");
    }

    public void recordWorkflowFailure(
            CompiledWorkflow workflow,
            long durationMs,
            Throwable error,
            List<NodeExecutionStep> steps,
            List<NodeExecutionEnvelope> envelopes,
            List<SecurityEvent> securityEvents) {
        WorkflowExecutionResult result = new WorkflowExecutionResult(
                workflow == null ? null : workflow.workflowId(),
                steps,
                envelopes,
                error == null ? "" : error.getMessage(),
                securityEvents);
        recordWorkflowOutcome(
                workflow,
                result,
                durationMs,
                "failed",
                error == null ? UNKNOWN : error.getClass().getSimpleName());
    }

    private void recordWorkflowOutcome(
            CompiledWorkflow workflow,
            WorkflowExecutionResult result,
            long durationMs,
            String status,
            String errorType) {
        String workflowId = workflow == null ? UNKNOWN : workflow.workflowId().toString();
        String workflowVersion = workflow == null ? UNKNOWN : String.valueOf(workflow.workflowVersion());

        meterRegistry.counter(
                "workflow_executions_total",
                "workflow_id", workflowId,
                "workflow_version", workflowVersion,
                "status", status,
                "error_type", normalize(errorType))
                .increment();

        Timer.builder("workflow_execution_duration_seconds")
                .description("Workflow execution duration")
                .tag("workflow_id", workflowId)
                .tag("workflow_version", workflowVersion)
                .tag("status", status)
                .register(meterRegistry)
                .record(java.time.Duration.ofMillis(Math.max(0, durationMs)));

        DistributionSummary.builder("workflow_steps_per_execution")
                .description("ADK step count per workflow execution")
                .tag("workflow_id", workflowId)
                .tag("workflow_version", workflowVersion)
                .tag("status", status)
                .register(meterRegistry)
                .record(result == null ? 0 : result.getSteps().size());

        if (result == null) {
            return;
        }

        if (result.getFinalOutput() == null || result.getFinalOutput().isBlank()) {
            meterRegistry.counter(
                    "agent_final_response_empty_total",
                    "workflow_id", workflowId,
                    "workflow_version", workflowVersion)
                    .increment();
        }

        recordNodeMetrics(workflow, result, status);
        recordSecurityEvents(workflowId, workflowVersion, result.getSecurityEvents());
    }

    private void recordNodeMetrics(
            CompiledWorkflow workflow,
            WorkflowExecutionResult result,
            String workflowStatus) {
        if (workflow == null) {
            return;
        }

        for (CompiledNode node : workflow.nodes()) {
            String nodeStatus = nodeExecuted(node, result) ? workflowStatus : "not_run";
            String nodeType = node.type() == null ? UNKNOWN : node.type().name();
            String agentType = agentType(node);
            String model = model(node);

            meterRegistry.counter(
                    "workflow_node_executions_total",
                    "workflow_id", workflow.workflowId().toString(),
                    "workflow_version", String.valueOf(workflow.workflowVersion()),
                    "node_type", nodeType,
                    "agent_type", agentType,
                    "status", nodeStatus)
                    .increment();

            if (nodeExecuted(node, result)) {
                meterRegistry.counter(
                        "agent_invocations_total",
                        "workflow_id", workflow.workflowId().toString(),
                        "node_type", nodeType,
                        "agent_type", agentType,
                        "model", model,
                        "status", nodeStatus)
                        .increment();
            }
        }
    }

    private void recordSecurityEvents(
            String workflowId,
            String workflowVersion,
            List<SecurityEvent> securityEvents) {
        for (SecurityEvent event : securityEvents == null ? List.<SecurityEvent>of() : securityEvents) {
            meterRegistry.counter(
                    "workflow_security_events_total",
                    "workflow_id", workflowId,
                    "workflow_version", workflowVersion,
                    "stage", normalize(event.getStage()),
                    "decision", normalize(event.getDecision()),
                    "severity", normalize(event.getSeverity()),
                    "status", normalize(event.getStatus()))
                    .increment();
        }
    }

    private boolean nodeExecuted(CompiledNode node, WorkflowExecutionResult result) {
        if (node == null || result == null) {
            return false;
        }
        String nodeId = node.id().toString();
        String nodeName = node.name();
        return result.getSteps().stream().anyMatch(step -> matchesNode(step.getAuthor(), nodeId, nodeName)
                || matchesNode(step.getNodeName(), nodeId, nodeName))
                || result.getEnvelopes().stream().anyMatch(envelope -> matchesNode(envelope.getNodeId(), nodeId, nodeName)
                        || matchesNode(envelope.getNodeName(), nodeId, nodeName));
    }

    private boolean matchesNode(String value, String nodeId, String nodeName) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return value.equals(nodeId)
                || value.endsWith(nodeId)
                || value.equals(nodeName);
    }

    @SuppressWarnings("unchecked")
    private String model(CompiledNode node) {
        Object model = node.spec().get("model");
        if (model instanceof String text && !text.isBlank()) {
            return text;
        }
        Object agent = node.spec().get("agent");
        if (agent instanceof java.util.Map<?, ?> map) {
            Object nestedModel = ((java.util.Map<String, Object>) map).get("model");
            if (nestedModel instanceof String text && !text.isBlank()) {
                return text;
            }
        }
        return UNKNOWN;
    }

    private String agentType(CompiledNode node) {
        if (node == null || node.type() == null) {
            return UNKNOWN;
        }
        return switch (node.type()) {
            case AI_NODE -> "llm";
            case TOOL_NODE, INTERNAL_TOOL_NODE -> "tool";
            case CODE_NODE -> "sandbox";
            case RAG_NODE -> "rag";
            case HUMAN_IN_THE_LOOP_NODE -> "human";
            case DECISION_NODE -> "decision";
            case TRANSFORMATION_NODE -> "transformation";
            case TRIGGER_NODE -> "trigger";
            case PARALLEL_EXECUTION_NODE -> "parallel";
            default -> node.type().name().toLowerCase();
        };
    }

    private void tag(io.micrometer.tracing.Span span, String key, String value) {
        if (value != null && !value.isBlank()) {
            span.tag(key, value);
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? UNKNOWN : value;
    }
}
