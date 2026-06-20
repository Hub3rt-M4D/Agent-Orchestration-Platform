package com.flabs.ai_firewall.service.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.api.FirewallStage;
import com.flabs.ai_firewall.service.FirewallInspection;
import com.flabs.ai_firewall.service.FirewallRule;

@Component
public class SensitiveDataPolicyRule implements FirewallRule {

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        for (Map<String, Object> node : FirewallInspection.nodes(request)) {
            String type = FirewallInspection.nodeType(node);
            if (!isAiBoundary(type)) {
                continue;
            }
            List<String> signals = FirewallInspection.findSensitiveSignals(FirewallInspection.nodeSpec(node), 3);
            if (!signals.isEmpty()) {
                findings.add(new FirewallFinding(
                        "SENSITIVE_DATA_TO_AI_BOUNDARY_OBSERVED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.MEDIUM,
                        54,
                        "El nodo puede exponer datos sensibles a un LLM, RAG o herramienta externa: " + String.join(", ", signals),
                        false,
                        List.of("Redactar secretos", "Usar vault o referencias indirectas antes de produccion")));
            }
        }

        if (request.stage() == FirewallStage.OUTPUT_AFTER_RUN) {
            List<String> outputSignals = FirewallInspection.findSensitiveSignals(request.output(), 3);
            if (!outputSignals.isEmpty()) {
                findings.add(new FirewallFinding(
                        "SENSITIVE_OUTPUT_LEAK",
                        FirewallDecision.BLOCK,
                        FirewallSeverity.CRITICAL,
                        94,
                        "El output contiene posibles secretos o credenciales: " + String.join(", ", outputSignals),
                        false,
                        List.of("Redactar output", "No propagar el resultado a otros nodos")));
            }
        }

        return findings;
    }

    private boolean isAiBoundary(String type) {
        return "AI_NODE".equals(type)
                || "TOOL_NODE".equals(type)
                || "INTERNAL_TOOL_NODE".equals(type)
                || "RAG_NODE".equals(type);
    }
}
