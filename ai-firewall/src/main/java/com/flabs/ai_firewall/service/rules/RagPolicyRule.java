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
public class RagPolicyRule implements FirewallRule {

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        for (Map<String, Object> node : FirewallInspection.nodes(request)) {
            if (!"RAG_NODE".equals(FirewallInspection.nodeType(node))) {
                continue;
            }
            Map<String, Object> spec = FirewallInspection.nodeSpec(node);
            Map<String, Object> scopePermissions = FirewallInspection.asMap(spec.get("scopePermissions"));
            if (scopePermissions.isEmpty()) {
                findings.add(new FirewallFinding(
                        "RAG_WITHOUT_SCOPE_OBSERVED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.LOW,
                        34,
                        "El nodo RAG no define permisos de alcance para recuperacion de datos; se permite en modo pruebas.",
                        false,
                        List.of("Definir scopePermissions antes de produccion")));
            }
        }
        return findings;
    }
}
