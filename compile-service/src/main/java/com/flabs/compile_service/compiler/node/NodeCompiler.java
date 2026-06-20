package com.flabs.compile_service.compiler.node;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.flabs.compile_service.config.CompilerProperties;
import com.flabs.compile_service.model.AdkLlmNode;
import com.flabs.compile_service.model.LlmModelResponse;
import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.NodeType;
import com.flabs.compile_service.model.compiled.CompiledNode;
import com.flabs.compile_service.model.compiled.CompiledNodeType;
import com.flabs.compile_service.model.compiled.RetryPolicy;
import com.flabs.compile_service.model.compiled.SandboxPolicy;
import com.flabs.compile_service.proxy.WorkflowServiceProxy;

@Component
public class NodeCompiler {

    private static final Logger log = LoggerFactory.getLogger(NodeCompiler.class);

    private final WorkflowServiceProxy workflowServiceProxy;
    private final CompilerProperties properties;

    public NodeCompiler(WorkflowServiceProxy workflowServiceProxy, CompilerProperties properties) {
        this.workflowServiceProxy = workflowServiceProxy;
        this.properties = properties;
    }

    /**
     * Fetches a node from the workflow-service and compiles it into an ADK-ready
     * DTO.
     * Currently only AI_NODE is supported.
     */
    public AdkLlmNode compile(UUID nodeId) {
        NodeResponse node = fetchNode(nodeId);
        return compileNode(node);
    }

    public CompiledNode compileForExecution(UUID nodeId) {
        return compileForExecution(fetchNode(nodeId));
    }

    public CompiledNode compileForExecution(NodeResponse node) {
        log.debug("Compilando nodo nodeId={} type={} name='{}' enabled={}",
                node.getId(), node.getType(), node.getName(), node.isEnabled());
        Map<String, Object> extra = node.getExtra();
        return new CompiledNode(
                node.getId(),
                CompiledNodeType.valueOf(node.getType().name()),
                node.getName(),
                node.getDescription(),
                node.isEnabled(),
                secondsToMillis(node.getTimeout()),
                new RetryPolicy(node.getMaxRetries(), secondsToMillis(node.getRetryDelay())),
                stringMap(extra.get("inputMapping")),
                stringMap(extra.get("outputMapping")),
                specFor(node));
    }

    private NodeResponse fetchNode(UUID nodeId) {
        ResponseEntity<NodeResponse> response = workflowServiceProxy.findByNodeId(nodeId);
        NodeResponse node = response.getBody();
        if (node == null) {
            log.warn("Nodo no encontrado nodeId={}", nodeId);
            throw new RuntimeException("Unable to load node with id " + nodeId);
        }
        return node;
    }

    private AdkLlmNode compileNode(NodeResponse node) {
        if (node.getType() != NodeType.AI_NODE) {
            log.warn("Tipo de nodo no soportado para compilacion ADK nodeId={} type={}", node.getId(), node.getType());
            throw new UnsupportedOperationException("Unsupported node type: " + node.getType());
        }
        return compileAiNode(node);
    }

    private AdkLlmNode compileAiNode(NodeResponse node) {
        Map<String, Object> extra = node.getExtra();

        AdkLlmNode adkNode = new AdkLlmNode();
        adkNode.setName(node.getName());
        adkNode.setDescription(node.getDescription());
        adkNode.setModel(aiModel(extra));
        adkNode.setInstructions((String) extra.get("promptTemplate"));
        adkNode.setTemperature(toInt(extra.get("temperature"), 0));
        adkNode.setTopP(toInt(extra.get("topP"), 0));
        adkNode.setMaxTokens(toInt(extra.get("maxTokens"), 0));
        return adkNode;
    }

    private Map<String, Object> specFor(NodeResponse node) {
        Map<String, Object> extra = node.getExtra();
        return switch (node.getType()) {
            case AI_NODE -> spec(
                    "model", aiModel(extra),
                    "instructions", text(extra.get("promptTemplate"), ""),
                    "temperature", toInt(extra.get("temperature"), 0),
                    "topP", toInt(extra.get("topP"), 0),
                    "maxTokens", toInt(extra.get("maxTokens"), 0),
                    "useTools", toBoolean(extra.get("useTools"), false),
                    "outputKey", text(extra.get("outputKey"), "llm." + node.getId() + ".output"));
            case CODE_NODE -> {
                Map<String, String> inputMapping = stringMap(extra.get("inputMapping"));
                List<String> inputKeys = inputKeys(extra, inputMapping);
                yield spec(
                        "language", enumName(extra.get("language")),
                        "content", text(extra.get("content"), ""),
                        "inputKeys", inputKeys.isEmpty() ? List.of("input", "userMessage") : inputKeys,
                        "outputKey", text(extra.get("outputKey"), "code." + node.getId() + ".output"),
                        "sandboxPolicy", SandboxPolicy.lockedDown());
            }
            case DECISION_NODE -> spec(
                    "expression", text(extra.get("expression"), ""),
                    "mode", text(extra.get("mode"), ""),
                    "resultKey", text(extra.get("resultKey"), "decision." + node.getId()));
            case HUMAN_IN_THE_LOOP_NODE -> spec(
                    "userPrompt", text(extra.get("userPrompt"), ""),
                    "answerType", enumName(extra.get("answerType")),
                    "answerOptions", objectMap(extra.get("answerOptions")),
                    "timeoutSec", toFloat(extra.get("timeoutSec"), 0),
                    "timeoutAction", text(extra.get("timeoutAction"), ""),
                    "defaultAnswer", objectMap(extra.get("defaultAnswer")),
                    "assignedRole", text(extra.get("assignedRole"), null),
                    "assignedUserId", uuidValue(extra.get("assignedUserId")),
                    "saveResponse", toBoolean(extra.get("saveResponse"), false),
                    "outputKey", text(extra.get("outputKey"), "human." + node.getId() + ".answer"));
            case PARALLEL_EXECUTION_NODE -> spec(
                    "executionNodes", uuidList(extra.get("executionNodes")),
                    "mergeStrategy", text(extra.get("mergeStrategy"), "shared_state"));
            case RAG_NODE -> spec(
                    "topK", toInt(extra.get("topK"), 0),
                    "similarityThreshold", toInt(extra.get("similarityThreshold"), 0),
                    "reranker", text(extra.get("reranker"), null),
                    "chunkOverlap", toInt(extra.get("chunkOverlap"), 0),
                    "scopePermissions", objectMap(extra.get("scopePermissions")),
                    "queryKey", text(extra.get("queryKey"), "rag." + node.getId() + ".query"),
                    "outputKey", text(extra.get("outputKey"), "rag." + node.getId() + ".output"));
            case TOOL_NODE -> spec(
                    "model", text(extra.get("model"), null),
                    "instructions", text(extra.get("instructions"), ""),
                    "serverIds", uuidList(extra.get("serverIds")),
                    "toolNamesByServer", objectMap(extra.get("toolNamesByServer")),
                    "outputKey", text(extra.get("outputKey"), "tool." + node.getId() + ".output"));
            case INTERNAL_TOOL_NODE -> spec(
                    "application", text(extra.get("application"), null),
                    "toolName", text(extra.get("toolName"), null),
                    "inputMapping", stringMap(extra.get("inputMapping")),
                    "outputMapping", stringMap(extra.get("outputMapping")),
                    "outputKey", text(extra.get("outputKey"), "tool." + node.getId() + ".output"));
            case TRANSFORMATION_NODE -> {
                Map<String, Object> inputSchema = objectMap(extra.get("inputSchema"));
                yield spec(
                        "transformationType", enumName(extra.get("transformationType")),
                        "expression", text(extra.get("expression"), ""),
                        "inputSchema", inputSchema,
                        "outputSchema", objectMap(extra.get("outputSchema")),
                        "inputKeys", inputKeys(extra, inputSchema),
                        "outputKey", text(extra.get("outputKey"), "transformation." + node.getId() + ".output"));
            }
            case TRIGGER_NODE -> spec(
                    "triggerType", enumName(extra.get("triggerType")),
                    "configuration", objectMap(firstPresent(extra, "configuration", "config")),
                    "payloadKey", text(extra.get("payloadKey"), "trigger.payload"));
            case WORKFLOWAGENT_NODE -> Map.of();
        };
    }

    private Map<String, Object> spec(Object... entries) {
        Map<String, Object> spec = new LinkedHashMap<>();
        for (int i = 0; i + 1 < entries.length; i += 2) {
            Object value = entries[i + 1];
            if (value != null) {
                spec.put((String) entries[i], value);
            }
        }
        return spec;
    }

    private long secondsToMillis(int seconds) {
        return seconds <= 0 ? 0 : seconds * 1_000L;
    }

    private Object firstPresent(Map<String, Object> values, String firstKey, String secondKey) {
        return values.containsKey(firstKey) ? values.get(firstKey) : values.get(secondKey);
    }

    private String text(Object value, String defaultValue) {
        return value == null ? defaultValue : String.valueOf(value);
    }

    private String aiModel(Map<String, Object> extra) {
        String configuredModel = text(extra.get("model"), null);
        if (!isBlank(configuredModel)) {
            return configuredModel;
        }
        UUID modelId = optionalUuid(extra.get("modelId"));
        if (modelId != null) {
            String resolvedModel = resolveProviderModel(modelId);
            if (!isBlank(resolvedModel)) {
                return resolvedModel;
            }
        }
        String defaultModel = properties.getAi().getDefaultModel();
        if (!isBlank(defaultModel)) {
            return defaultModel;
        }
        throw new IllegalStateException("AI model is required");
    }

    private String resolveProviderModel(UUID modelId) {
        try {
            ResponseEntity<LlmModelResponse> response = workflowServiceProxy.findLlmModelById(modelId);
            LlmModelResponse model = response.getBody();
            return model == null ? null : model.providerModel();
        } catch (Exception e) {
            log.warn("No se pudo resolver modelo LLM modelId={} error={}", modelId, e.getMessage());
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String enumName(Object value) {
        if (value instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        return value == null ? null : String.valueOf(value);
    }

    private int toInt(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text);
        }
        return defaultValue;
    }

    private float toFloat(Object value, float defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).floatValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Float.parseFloat(text);
        }
        return defaultValue;
    }

    private boolean toBoolean(Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private UUID uuidValue(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String text && !text.isBlank()) {
            return UUID.fromString(text);
        }
        return null;
    }

    private UUID optionalUuid(Object value) {
        try {
            return uuidValue(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private List<UUID> uuidList(Object value) {
        if (!(value instanceof Iterable<?> values)) {
            return List.of();
        }
        List<UUID> uuids = new ArrayList<>();
        for (Object item : values) {
            UUID uuid = uuidValue(item);
            if (uuid != null) {
                uuids.add(uuid);
            }
        }
        return uuids;
    }

    private List<String> stringList(Object value) {
        if (!(value instanceof Iterable<?> values)) {
            return List.of();
        }
        List<String> strings = new ArrayList<>();
        for (Object item : values) {
            if (item != null) {
                strings.add(String.valueOf(item));
            }
        }
        return strings;
    }

    private List<String> inputKeys(Map<String, Object> extra, Map<?, ?> fallbackSource) {
        List<String> configuredInputKeys = stringList(extra.get("inputKeys"));
        if (!configuredInputKeys.isEmpty()) {
            return configuredInputKeys;
        }
        if (fallbackSource.isEmpty()) {
            return List.of();
        }
        List<String> keys = new ArrayList<>();
        fallbackSource.values().stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .forEach(keys::add);
        if (!keys.isEmpty()) {
            return keys;
        }
        fallbackSource.keySet().stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .forEach(keys::add);
        return keys;
    }

    private Map<String, Object> objectMap(Object value) {
        if (!(value instanceof Map<?, ?> raw)) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((key, mapValue) -> {
            if (key != null && mapValue != null) {
                result.put(String.valueOf(key), mapValue);
            }
        });
        return result;
    }

    private Map<String, String> stringMap(Object value) {
        if (!(value instanceof Map<?, ?> raw)) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        raw.forEach((key, mapValue) -> {
            if (key != null && mapValue != null) {
                result.put(String.valueOf(key), String.valueOf(mapValue));
            }
        });
        return result;
    }
}
