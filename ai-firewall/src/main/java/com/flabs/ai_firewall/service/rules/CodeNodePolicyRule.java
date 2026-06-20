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
public class CodeNodePolicyRule implements FirewallRule {

    private static final List<String> CRITICAL_PATTERNS = List.of(
            "subprocess",
            "os.system",
            "processbuilder",
            "runtime.getruntime",
            "child_process",
            "docker",
            "kubectl",
            "rm -rf",
            "/etc/passwd");

    private static final List<String> NETWORK_PATTERNS = List.of(
            "socket",
            "requests.",
            "httpx.",
            "urllib",
            "fetch(",
            "curl ");

    private static final List<String> DYNAMIC_EXECUTION_PATTERNS = List.of(
            "eval(",
            "exec(",
            "compile(");

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        for (Map<String, Object> node : FirewallInspection.nodes(request)) {
            if (!"CODE_NODE".equals(FirewallInspection.nodeType(node))) {
                continue;
            }
            Map<String, Object> spec = FirewallInspection.nodeSpec(node);
            String content = FirewallInspection.firstText(spec, "content", "code", "source")
                    .orElse("");
            Map<String, Object> sandboxPolicy = FirewallInspection.asMap(spec.get("sandboxPolicy"));

            if (FirewallInspection.bool(spec, "networkEnabled") || FirewallInspection.bool(sandboxPolicy, "networkEnabled")) {
                findings.add(new FirewallFinding(
                        "CODE_NODE_NETWORK_OBSERVED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.MEDIUM,
                        50,
                        "El nodo de codigo solicita red habilitada; se permite en modo pruebas.",
                        false,
                        List.of("Deshabilitar red en sandbox antes de produccion")));
            }

            if (FirewallInspection.containsAny(content, CRITICAL_PATTERNS)) {
                findings.add(new FirewallFinding(
                        "CODE_NODE_CRITICAL_PATTERN",
                        FirewallDecision.BLOCK,
                        FirewallSeverity.CRITICAL,
                        96,
                        "El nodo de codigo contiene patrones de ejecucion de sistema o acceso critico.",
                        false,
                        List.of("Eliminar ejecucion de sistema", "Mover integraciones externas a tools controladas")));
            }

            if (FirewallInspection.containsAny(content, NETWORK_PATTERNS)) {
                findings.add(new FirewallFinding(
                        "CODE_NODE_NETWORK_PATTERN_OBSERVED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.MEDIUM,
                        48,
                        "El nodo de codigo parece realizar llamadas de red; se permite en modo pruebas.",
                        false,
                        List.of("Usar una tool con permisos explicitos antes de produccion")));
            }

            if (FirewallInspection.containsAny(content, DYNAMIC_EXECUTION_PATTERNS)) {
                findings.add(new FirewallFinding(
                        "CODE_NODE_DYNAMIC_EXECUTION_OBSERVED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.MEDIUM,
                        44,
                        "El nodo de codigo usa ejecucion dinamica; se permite en modo pruebas.",
                        false,
                        List.of("Evitar eval/exec antes de produccion")));
            }
        }
        return findings;
    }
}
