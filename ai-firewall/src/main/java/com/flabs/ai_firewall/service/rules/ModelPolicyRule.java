package com.flabs.ai_firewall.service.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.service.FirewallInspection;
import com.flabs.ai_firewall.service.FirewallPolicyProperties;
import com.flabs.ai_firewall.service.FirewallRule;

@Component
public class ModelPolicyRule implements FirewallRule {

    private static final Pattern UUID_PATTERN = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
            Pattern.CASE_INSENSITIVE);

    private final FirewallPolicyProperties properties;

    public ModelPolicyRule(FirewallPolicyProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = new ArrayList<>();
        List<String> allowed = properties.getAllowedModels().stream()
                .map(model -> model.toLowerCase(Locale.ROOT))
                .toList();

        for (Map<String, Object> node : FirewallInspection.nodes(request)) {
            String type = FirewallInspection.nodeType(node);
            if (!"AI_NODE".equals(type) && !"TOOL_NODE".equals(type)) {
                continue;
            }

            Map<String, Object> spec = FirewallInspection.nodeSpec(node);
            String model = FirewallInspection.firstText(spec, "model", "modelName").orElse("");
            if (model.isBlank()) {
                continue;
            }
            if (UUID_PATTERN.matcher(model.trim()).matches()) {
                continue;
            }

            String normalized = model.toLowerCase(Locale.ROOT);
            if (!allowed.isEmpty() && allowed.stream().noneMatch(normalized::contains)) {
                findings.add(new FirewallFinding(
                        "MODEL_NOT_ALLOWED",
                        FirewallDecision.ALLOW,
                        FirewallSeverity.LOW,
                        32,
                        "El modelo '" + model + "' no esta en la lista permitida por politica; se permite en modo pruebas.",
                        false,
                        List.of("Cambiar a un modelo permitido antes de produccion")));
            }
        }
        return findings;
    }
}
