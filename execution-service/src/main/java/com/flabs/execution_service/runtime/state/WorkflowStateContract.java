package com.flabs.execution_service.runtime.state;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WorkflowStateContract {

    private static final Pattern TEMPLATE_REF = Pattern.compile("\\{\\{\\s*([^}]+?)\\s*}}");

    public static final String INPUTS = "inputs";
    public static final String INPUT = "input";
    public static final String NODES = "nodes";
    public static final String TRIGGER = "trigger";
    public static final String WORKFLOW = "workflow";

    private WorkflowStateContract() {
    }

    public static Map<String, Object> standardInputs(Map<String, Object> state) {
        if (state == null) {
            return new LinkedHashMap<>();
        }
        refresh(state);
        Map<String, Object> inputs = new LinkedHashMap<>(publicInputs(state));
        inputs.put(WORKFLOW, mapValue(state.get(WORKFLOW)));
        inputs.put(TRIGGER, mapValue(state.get(TRIGGER)));
        inputs.put(NODES, mapValue(state.get(NODES)));
        return inputs;
    }

    public static Map<String, Object> publicInputs(Map<String, Object> state) {
        Map<String, Object> inputs = new LinkedHashMap<>();
        if (state == null) {
            return inputs;
        }
        state.forEach((key, value) -> {
            if (key == null || value == null || isReservedKey(key)) {
                return;
            }
            inputs.put(key, value);
        });
        return inputs;
    }

    public static void refresh(Map<String, Object> state) {
        if (state == null) {
            return;
        }

        Map<String, Object> workflow = mapValue(state.get(WORKFLOW));
        copyIfPresent(state, workflow, "__workflow.id", "id");
        copyIfPresent(state, workflow, "__workflow.status", "status");
        copyIfPresent(state, workflow, "__workflow.resume_from_node_id", "resumeFromNodeId");
        if (!workflow.isEmpty()) {
            state.put(WORKFLOW, workflow);
        }

        Map<String, Object> trigger = mapValue(state.get(TRIGGER));
        Object payload = state.get("trigger.payload");
        if (payload != null) {
            trigger.put("payload", payload);
        }
        state.forEach((key, value) -> {
            if (key != null && key.startsWith("trigger.") && value != null) {
                putPath(trigger, key.substring("trigger.".length()), value);
            }
        });
        if (!trigger.isEmpty()) {
            state.put(TRIGGER, trigger);
        }

        if (!state.containsKey(NODES)) {
            state.put(NODES, new LinkedHashMap<String, Object>());
        }
        Map<String, Object> publicInputs = publicInputs(state);
        state.put(INPUTS, publicInputs);
        state.put(INPUT, publicInputs);
    }

    public static Map<String, Object> nodesWithOutput(
            Map<String, Object> state,
            UUID nodeId,
            String outputKey,
            Object output,
            long durationMillis) {
        Map<String, Object> nodes = mapValue(state == null ? null : state.get(NODES));
        Map<String, Object> node = mapValue(nodes.get(nodeId.toString()));
        Map<String, Object> outputs = mapValue(node.get("outputs"));
        outputs.put(outputKey == null || outputKey.isBlank() ? "output" : outputKey, output);
        node.put("id", nodeId.toString());
        node.put("status", "ok");
        node.put("outputs", outputs);

        Map<String, Object> metadata = mapValue(node.get("metadata"));
        metadata.put("durationMs", durationMillis);
        node.put("metadata", metadata);

        nodes.put(nodeId.toString(), node);
        return nodes;
    }

    public static Map<String, Object> nodesWithStatus(
            Map<String, Object> state,
            UUID nodeId,
            String status,
            String message) {
        Map<String, Object> nodes = mapValue(state == null ? null : state.get(NODES));
        Map<String, Object> node = mapValue(nodes.get(nodeId.toString()));
        node.put("id", nodeId.toString());
        node.put("status", status);
        if (message != null && !message.isBlank()) {
            node.put("message", message);
        }
        nodes.put(nodeId.toString(), node);
        return nodes;
    }

    public static Object resolve(Map<String, Object> state, String path) {
        if (state == null || path == null || path.isBlank()) {
            return null;
        }
        if (state.containsKey(path)) {
            return state.get(path);
        }

        Object current = state;
        String[] parts = path.split("\\.");
        for (int i = 0; i < parts.length; i++) {
            if (!(current instanceof Map<?, ?> map)) {
                return null;
            }
            String remainingPath = String.join(".", java.util.Arrays.copyOfRange(parts, i, parts.length));
            if (map.containsKey(remainingPath)) {
                return map.get(remainingPath);
            }
            current = map.get(parts[i]);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    public static String renderTemplate(String template, Map<String, Object> state) {
        if (template == null || template.isBlank()) {
            return "";
        }
        refresh(state);
        Matcher matcher = TEMPLATE_REF.matcher(template);
        StringBuffer rendered = new StringBuffer();
        while (matcher.find()) {
            String path = matcher.group(1).trim();
            Object value = resolve(state, path);
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }

    public static Map<String, Object> mapValue(Object value) {
        Map<String, Object> copy = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, item) -> {
                if (key != null && item != null) {
                    copy.put(String.valueOf(key), item);
                }
            });
        }
        return copy;
    }

    private static void copyIfPresent(
            Map<String, Object> state,
            Map<String, Object> target,
            String sourceKey,
            String targetKey) {
        Object value = state.get(sourceKey);
        if (value != null) {
            target.put(targetKey, value);
        }
    }

    @SuppressWarnings("unchecked")
    private static void putPath(Map<String, Object> target, String path, Object value) {
        if (path == null || path.isBlank()) {
            return;
        }
        String[] parts = path.split("\\.");
        Map<String, Object> current = target;
        for (int i = 0; i < parts.length - 1; i++) {
            Object next = current.get(parts[i]);
            if (!(next instanceof Map<?, ?>)) {
                next = new LinkedHashMap<String, Object>();
                current.put(parts[i], next);
            } else {
                next = mapValue(next);
                current.put(parts[i], next);
            }
            current = (Map<String, Object>) next;
        }
        current.put(parts[parts.length - 1], value);
    }

    private static boolean isReservedKey(String key) {
        return key.startsWith("__")
                || key.startsWith("_")
                || INPUTS.equals(key)
                || INPUT.equals(key)
                || NODES.equals(key)
                || TRIGGER.equals(key)
                || WORKFLOW.equals(key);
    }
}
