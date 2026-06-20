package com.flabs.execution_service.firewall;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.flabs.execution_service.exceptions.AiFirewallExecutionException;
import com.flabs.execution_service.exceptions.AgentExecutionException;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.service.ExecutionRequestContext;

@Service
public class AiFirewallGuardService {

    private static final Logger log = LoggerFactory.getLogger(AiFirewallGuardService.class);

    private final AiFirewallClient client;
    private final boolean enabled;
    private final boolean failClosed;

    public AiFirewallGuardService(
            AiFirewallClient client,
            @Value("${ai-firewall.guard.enabled:true}") boolean enabled,
            @Value("${ai-firewall.guard.fail-closed:false}") boolean failClosed) {
        this.client = client;
        this.enabled = enabled;
        this.failClosed = failClosed;
    }

    public SecurityEvent validateWorkflowPreflight(CompiledWorkflow workflow, ExecutionRequestContext context) {
        if (!enabled) {
            return null;
        }
        FirewallAnalysisRequest request = new FirewallAnalysisRequest(
                FirewallStage.EXECUTION_START,
                context.userId(),
                null,
                workflowPayload(workflow),
                Map.of(),
                workflow.nodes().stream().map(this::nodePayload).toList(),
                inputPayload(context),
                Map.of("type", "EXECUTION_START"),
                null);
        return enforce(FirewallStage.EXECUTION_START, "iniciar ejecucion de workflow", null, null,
                () -> client.preflightExecution(request));
    }

    public SecurityEvent validateNodePreflight(CompiledNode node, ExecutionRequestContext context) {
        if (!enabled) {
            return null;
        }
        FirewallAnalysisRequest request = new FirewallAnalysisRequest(
                FirewallStage.NODE_BEFORE_RUN,
                context.userId(),
                null,
                Map.of(),
                nodePayload(node),
                List.of(),
                inputPayload(context),
                Map.of("type", "NODE_BEFORE_RUN"),
                null);
        return enforce(FirewallStage.NODE_BEFORE_RUN, "ejecutar nodo", stringValue(node.id()), node.name(),
                () -> client.analyzeNode(request));
    }

    public SecurityEvent validateOutput(UUID workflowId, CompiledWorkflow workflow, ExecutionRequestContext context, Object output) {
        if (!enabled) {
            return null;
        }
        FirewallAnalysisRequest request = new FirewallAnalysisRequest(
                FirewallStage.OUTPUT_AFTER_RUN,
                context.userId(),
                null,
                workflow == null ? workflowReference(workflowId) : workflowPayload(workflow),
                Map.of(),
                workflow == null ? List.of() : workflow.nodes().stream().map(this::nodePayload).toList(),
                inputPayload(context),
                Map.of("type", "OUTPUT_AFTER_RUN"),
                output);
        return enforce(FirewallStage.OUTPUT_AFTER_RUN, "propagar output de ejecucion", null, null,
                () -> client.analyzeOutput(request));
    }

    private SecurityEvent enforce(
            FirewallStage stage,
            String operation,
            String nodeId,
            String nodeName,
            FirewallCall call) {
        long start = System.currentTimeMillis();
        try {
            FirewallAnalysisResponse response = call.execute();
            long durationMs = System.currentTimeMillis() - start;
            SecurityEvent event = eventFromResponse(stage, operation, nodeId, nodeName, response, durationMs);
            logFirewallEvent(event);
            if (response == null || response.decision() == null || response.decision() == FirewallDecision.ALLOW) {
                return event;
            }
            throw new AiFirewallExecutionException(formatViolation(operation, response), event);
        } catch (AiFirewallExecutionException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            long durationMs = System.currentTimeMillis() - start;
            SecurityEvent event = errorEvent(stage, operation, nodeId, nodeName, ex, durationMs);
            if (failClosed) {
                event.setStatus("blocked");
                event.setDecision(FirewallDecision.BLOCK.name());
                event.setRiskScore(100);
                event.setSeverity("HIGH");
                logFirewallEvent(event);
                throw new AiFirewallExecutionException("AI Firewall no disponible para " + operation + ": " + ex.getMessage(), ex, event);
            }
            log.warn("AI Firewall no disponible; se permite operacion={} por fail-open. error={}",
                    operation, ex.getMessage());
            logFirewallEvent(event);
            return event;
        }
    }

    private SecurityEvent eventFromResponse(
            FirewallStage fallbackStage,
            String operation,
            String nodeId,
            String nodeName,
            FirewallAnalysisResponse response,
            long durationMs) {
        FirewallStage stage = response == null || response.stage() == null ? fallbackStage : response.stage();
        FirewallDecision decision = response == null || response.decision() == null
                ? FirewallDecision.ALLOW
                : response.decision();
        String status = decision == FirewallDecision.ALLOW ? "ok" : "blocked";
        return new SecurityEvent(
                UUID.randomUUID().toString(),
                response == null ? null : response.caseId(),
                stage.name(),
                operation,
                status,
                decision.name(),
                response == null || response.severity() == null ? "LOW" : response.severity(),
                response == null ? 0 : response.riskScore(),
                nodeId,
                nodeName,
                response == null ? List.of() : response.reasons(),
                response == null ? List.of() : response.matchedRules(),
                response == null ? List.of() : response.suggestedActions(),
                response == null ? List.of() : response.findings(),
                response == null ? Map.of() : response.judge(),
                durationMs,
                Instant.now().toString());
    }

    private SecurityEvent errorEvent(
            FirewallStage stage,
            String operation,
            String nodeId,
            String nodeName,
            RuntimeException error,
            long durationMs) {
        return new SecurityEvent(
                UUID.randomUUID().toString(),
                null,
                stage.name(),
                operation,
                "error",
                FirewallDecision.ALLOW.name(),
                "MEDIUM",
                0,
                nodeId,
                nodeName,
                List.of("AI Firewall no disponible: " + error.getMessage()),
                List.of(),
                List.of("Revisar disponibilidad del servicio ai-firewall."),
                List.of(),
                Map.of(),
                durationMs,
                Instant.now().toString());
    }

    private void logFirewallEvent(SecurityEvent event) {
        if (event == null) {
            return;
        }
        if ("blocked".equals(event.getStatus())) {
            log.warn("AI Firewall evaluacion stage={} decision={} severity={} riskScore={} operation={} nodeId={} reasons={}",
                    event.getStage(), event.getDecision(), event.getSeverity(), event.getRiskScore(),
                    event.getOperation(), event.getNodeId(), event.getReasons());
            return;
        }
        log.info("AI Firewall evaluacion stage={} status={} decision={} riskScore={} operation={} nodeId={} durationMs={}",
                event.getStage(), event.getStatus(), event.getDecision(), event.getRiskScore(),
                event.getOperation(), event.getNodeId(), event.getDurationMs());
    }

    private String formatViolation(String operation, FirewallAnalysisResponse response) {
        String reasons = response.reasons() == null || response.reasons().isEmpty()
                ? "sin razon detallada"
                : String.join("; ", response.reasons());
        return "AI Firewall impidio " + operation
                + " decision=" + response.decision()
                + " severity=" + response.severity()
                + " riskScore=" + response.riskScore()
                + " reasons=" + reasons;
    }

    private Map<String, Object> workflowPayload(CompiledWorkflow workflow) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workflowId", stringValue(workflow.workflowId()));
        payload.put("compiledWorkflowId", stringValue(workflow.compiledWorkflowId()));
        payload.put("workflowVersion", workflow.workflowVersion());
        payload.put("compilerVersion", workflow.compilerVersion());
        payload.put("contractVersion", workflow.contractVersion());
        payload.put("sourceHash", workflow.sourceHash());
        payload.put("entryNodeId", stringValue(workflow.entryNodeId()));
        payload.put("trigger", workflow.trigger());
        payload.put("executionOrder", workflow.executionOrder().stream().map(this::stringValue).toList());
        return payload;
    }

    private Map<String, Object> workflowReference(UUID workflowId) {
        if (workflowId == null) {
            return Map.of();
        }
        return Map.of("workflowId", workflowId.toString());
    }

    private Map<String, Object> nodePayload(CompiledNode node) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nodeId", stringValue(node.id()));
        payload.put("type", node.type() == null ? null : node.type().name());
        payload.put("name", node.name());
        payload.put("description", node.description());
        payload.put("enabled", node.enabled());
        payload.put("timeoutMs", node.timeoutMs());
        payload.put("inputMapping", node.inputMapping());
        payload.put("outputMapping", node.outputMapping());
        payload.put("spec", node.spec());
        return payload;
    }

    private Map<String, Object> inputPayload(ExecutionRequestContext context) {
        Map<String, Object> payload = new LinkedHashMap<>(context.initialState());
        payload.put("userMessage", context.userMessage());
        payload.put("workflowName", context.workflowName());
        payload.put("sessionId", context.sessionId());
        return payload;
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    @FunctionalInterface
    private interface FirewallCall {
        FirewallAnalysisResponse execute();
    }
}
