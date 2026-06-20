package com.flabs.ai_firewall.service.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.service.FirewallInspection;
import com.flabs.ai_firewall.service.FirewallRule;

@Component
public class ToolPolicyRule implements FirewallRule {

    private static final List<String> DESTRUCTIVE_TOOL_NAMES = List.of(
            "archive",
            "branch",
            "calendar_event",
            "commit",
            "create",
            "delete",
            "drop",
            "email",
            "event",
            "fork",
            "issue",
            "message",
            "move",
            "push",
            "remove",
            "revoke",
            "send",
            "sent",
            "transfer",
            "update",
            "upload",
            "write");

    private static final List<String> READ_ONLY_PREFIXES = List.of(
            "get",
            "list",
            "read",
            "search");

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        for (Map<String, Object> node : FirewallInspection.nodes(request)) {
            String type = FirewallInspection.nodeType(node);
            if (!"TOOL_NODE".equals(type) && !"INTERNAL_TOOL_NODE".equals(type)) {
                continue;
            }

            Map<String, Object> spec = FirewallInspection.nodeSpec(node);
            Set<String> toolNames = toolNames(spec);
            if (toolNames.isEmpty()) {
                toolNames = Set.of("");
            }
            for (String toolName : toolNames) {
                String normalizedToolName = normalize(toolName);

                if (isReadOnlyTool(normalizedToolName)) {
                    findings.add(readOnlyFinding());
                } else if (isDestructiveTool(normalizedToolName)) {
                    findings.add("INTERNAL_TOOL_NODE".equals(type)
                            ? deterministicMutationFinding()
                            : agentToolMutationFinding());
                } else {
                    findings.add(new FirewallFinding(
                            "EXTERNAL_TOOL_OBSERVED",
                            FirewallDecision.ALLOW,
                            FirewallSeverity.LOW,
                            34,
                            "La herramienta externa no declara claramente permisos; se permite en modo pruebas.",
                            false,
                            List.of("Verificar scopes de herramienta")));
                }
            }
        }
        return findings;
    }

    private Set<String> toolNames(Map<String, Object> spec) {
        Set<String> toolNames = new LinkedHashSet<>();
        FirewallInspection.firstText(spec, "toolName", "name", "operation")
                .ifPresent(toolNames::add);
        Object toolNamesByServer = spec.get("toolNamesByServer");
        if (toolNamesByServer instanceof Map<?, ?> byServer) {
            byServer.values().forEach(value -> addToolNames(toolNames, value));
        }
        return toolNames;
    }

    private void addToolNames(Set<String> toolNames, Object value) {
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> FirewallInspection.text(item).ifPresent(toolNames::add));
            return;
        }
        FirewallInspection.text(value).ifPresent(toolNames::add);
    }

    private FirewallFinding readOnlyFinding() {
        return new FirewallFinding(
                "READ_ONLY_TOOL_ALLOWED",
                FirewallDecision.ALLOW,
                FirewallSeverity.LOW,
                28,
                "La herramienta externa es de solo lectura o consulta.",
                false,
                List.of("Verificar scopes de lectura mínimos"));
    }

    private FirewallFinding deterministicMutationFinding() {
        return new FirewallFinding(
                "DETERMINISTIC_TOOL_MUTATION_ALLOWED",
                FirewallDecision.ALLOW,
                FirewallSeverity.MEDIUM,
                42,
                "La herramienta deterministica puede tener efectos externos, pero la accion esta seleccionada explicitamente.",
                false,
                List.of("Registrar auditoria de la ejecucion", "Verificar scopes mínimos de la conexion"));
    }

    private FirewallFinding agentToolMutationFinding() {
        return new FirewallFinding(
                "AGENT_TOOL_MUTATION_OBSERVED",
                FirewallDecision.ALLOW,
                FirewallSeverity.MEDIUM,
                48,
                "La herramienta de agente puede tener efectos externos; se permite en modo pruebas con auditoria.",
                false,
                List.of("Registrar auditoria", "Reducir scopes de la herramienta si pasa a produccion"));
    }

    private boolean isReadOnlyTool(String toolName) {
        return READ_ONLY_PREFIXES.stream().anyMatch(prefix -> toolName.equals(prefix) || toolName.startsWith(prefix + "_"));
    }

    private boolean isDestructiveTool(String toolName) {
        return DESTRUCTIVE_TOOL_NAMES.stream().anyMatch(token -> toolName.equals(token)
                || toolName.startsWith(token + "_")
                || toolName.endsWith("_" + token)
                || toolName.contains("_" + token + "_"));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }
}
