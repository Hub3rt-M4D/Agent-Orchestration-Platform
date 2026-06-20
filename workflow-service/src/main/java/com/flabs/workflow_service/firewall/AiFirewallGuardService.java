package com.flabs.workflow_service.firewall;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.web.CreateWorkflowRequest;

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

    public void validateWorkflowSave(CreateWorkflowRequest request) {
        if (!enabled) {
            return;
        }
        FirewallAnalysisRequest firewallRequest = new FirewallAnalysisRequest(
                FirewallStage.WORKFLOW_SAVE,
                request.getCreadoPor() == null ? null : request.getCreadoPor().toString(),
                null,
                workflowPayload(request),
                Map.of(),
                List.of(),
                Map.of(),
                Map.of("type", "WORKFLOW_SAVE"),
                null);
        observe("guardar workflow", () -> client.analyzeWorkflow(firewallRequest));
    }

    public void validateNodeSave(CreateNodeRequest request) {
        if (!enabled) {
            return;
        }
        FirewallAnalysisRequest firewallRequest = new FirewallAnalysisRequest(
                FirewallStage.NODE_SAVE,
                null,
                null,
                workflowReference(request.getWorkflowId()),
                nodePayload(request),
                List.of(),
                Map.of(),
                Map.of("type", "NODE_SAVE"),
                null);
        observe("guardar nodo", () -> client.analyzeNode(firewallRequest));
    }

    private void observe(String operation, FirewallCall call) {
        try {
            FirewallAnalysisResponse response = call.execute();
            if (response == null || response.decision() == null || response.decision() == FirewallDecision.ALLOW) {
                return;
            }
            log.warn("{}; guardado permitido porque los bloqueos del AI Firewall se aplican en ejecucion",
                    formatObservation(operation, response));
        } catch (RuntimeException ex) {
            log.warn("AI Firewall no disponible para {}; guardado permitido porque los bloqueos se aplican en ejecucion. failClosed={} error={}",
                    operation, failClosed, ex.getMessage());
        }
    }

    private String formatObservation(String operation, FirewallAnalysisResponse response) {
        String reasons = response.reasons() == null || response.reasons().isEmpty()
                ? "sin razon detallada"
                : String.join("; ", response.reasons());
        return "AI Firewall observo riesgo al " + operation
                + " decision=" + response.decision()
                + " severity=" + response.severity()
                + " riskScore=" + response.riskScore()
                + " reasons=" + reasons;
    }

    private Map<String, Object> workflowPayload(CreateWorkflowRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projectId", stringValue(request.getProyectoId()));
        payload.put("agentId", stringValue(request.getAgenteId()));
        payload.put("createdBy", stringValue(request.getCreadoPor()));
        payload.put("name", request.getNombre());
        payload.put("description", request.getDescripcion());
        payload.put("version", request.getVersion());
        payload.put("status", request.getEstado() == null ? null : request.getEstado().name());
        payload.put("triggerType", request.getTriggerType() == null ? null : request.getTriggerType().name());
        payload.put("cronExpression", request.getCronExpression());
        payload.put("hasWebhookSecret", request.getWebhookSecret() != null && !request.getWebhookSecret().isBlank());
        payload.put("adjacencyMatrix", request.getAdjacencyMatrix());
        return payload;
    }

    private Map<String, Object> nodePayload(CreateNodeRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", request.getType() == null ? null : request.getType().name());
        payload.put("name", request.getName());
        payload.put("description", request.getDescription());
        payload.put("enabled", request.isEnabled());
        payload.put("timeout", request.getTimeout());
        payload.put("maxRetries", request.getMaxRetries());
        payload.put("retryDelay", request.getRetryDelay());
        payload.put("workflowId", stringValue(request.getWorkflowId()));
        payload.put("spec", request.getConfig());
        return payload;
    }

    private Map<String, Object> workflowReference(Object workflowId) {
        if (workflowId == null) {
            return Map.of();
        }
        return Map.of("workflowId", workflowId.toString());
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    @FunctionalInterface
    private interface FirewallCall {
        FirewallAnalysisResponse execute();
    }
}
