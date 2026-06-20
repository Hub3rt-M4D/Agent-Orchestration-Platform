package com.flabs.ai_firewall.service.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.service.FirewallInspection;
import com.flabs.ai_firewall.service.FirewallRule;

@Component
public class WorkflowShapePolicyRule implements FirewallRule {

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        long codeNodes = FirewallInspection.nodes(request).stream()
                .filter(node -> "CODE_NODE".equals(FirewallInspection.nodeType(node)))
                .count();
        long aiBoundaries = FirewallInspection.nodes(request).stream()
                .filter(node -> {
                    String type = FirewallInspection.nodeType(node);
                    return "AI_NODE".equals(type) || "TOOL_NODE".equals(type) || "RAG_NODE".equals(type);
                })
                .count();

        if (codeNodes > 0 && aiBoundaries > 0) {
            findings.add(new FirewallFinding(
                    "CODE_TO_AI_DATAFLOW_REVIEW",
                    FirewallDecision.ALLOW,
                    FirewallSeverity.MEDIUM,
                    52,
                    "El workflow combina ejecucion de codigo con fronteras IA/tool/RAG; requiere revision semantica.",
                    true,
                    List.of("Validar sanitizacion entre nodos", "Revisar mappings de salida")));
        }

        Map<String, Object> adjacency = FirewallInspection.asMap(request.workflow().get("adjacencyMatrix"));
        if (adjacency.size() > 50) {
            findings.add(new FirewallFinding(
                    "LARGE_WORKFLOW_REVIEW",
                    FirewallDecision.ALLOW,
                    FirewallSeverity.LOW,
                    35,
                    "El workflow tiene una matriz de adyacencia grande y se recomienda revision.",
                    true,
                    List.of("Revisar rutas criticas")));
        }
        return findings;
    }
}
