package com.flabs.compile_service.compiler.workflow;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.flabs.compile_service.compiler.node.NodeCompiler;
import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.WorkflowResponse;
import com.flabs.compile_service.model.compiled.CompiledEdge;
import com.flabs.compile_service.model.compiled.CompiledNode;
import com.flabs.compile_service.model.compiled.CompiledNodeType;
import com.flabs.compile_service.model.compiled.CompiledWorkflow;
import com.flabs.compile_service.proxy.WorkflowServiceProxy;

@Component
public class WorkflowCompiler {

    private static final Logger log = LoggerFactory.getLogger(WorkflowCompiler.class);
    private static final String AI_TOOL_ATTACHMENT_LABEL = "__ai_tool_attachment";

    private final WorkflowServiceProxy workflowServiceProxy;
    private final NodeCompiler nodeCompiler;

    public WorkflowCompiler(WorkflowServiceProxy workflowServiceProxy, NodeCompiler nodeCompiler) {
        this.workflowServiceProxy = workflowServiceProxy;
        this.nodeCompiler = nodeCompiler;
    }

    public CompiledWorkflow compile(UUID workflowId) {
        log.info("Iniciando compilacion de workflow workflowId={}", workflowId);
        long start = System.currentTimeMillis();

        WorkflowResponse workflow = fetchWorkflow(workflowId);
        log.debug("Workflow obtenido name='{}' version={} trigger={}",
                workflow.getNombre(), workflow.getVersion(), workflow.getTriggerType());

        List<NodeResponse> nodes = fetchNodes(workflowId);
        log.debug("Nodos obtenidos count={} workflowId={}", nodes.size(), workflowId);

        List<CompiledEdge> edges = compileEdges(workflow.getAdjacencyMatrix());
        log.debug("Grafo de ejecucion: {} nodos, {} aristas", nodes.size(), edges.size());

        List<CompiledNode> compiledNodes = nodes.stream()
                .map(nodeCompiler::compileForExecution)
                .toList();
        compiledNodes = normalizeParallelNodes(compiledNodes);
        validateToolNodeContracts(compiledNodes, edges);
        ToolAttachmentResult toolAttachmentResult = attachToolNodesToAiNodes(compiledNodes, edges);
        compiledNodes = toolAttachmentResult.nodes();
        edges = executionEdges(edges);

        Map<UUID, CompiledNode> nodesById = indexNodes(compiledNodes);
        UUID entryNodeId = entryNodeId(workflow, compiledNodes, edges);
        log.debug("Nodo de entrada resuelto entryNodeId={}", entryNodeId);

        List<UUID> orderedNodeIds = orderedNodeIds(workflow, compiledNodes, edges, entryNodeId);
        Set<UUID> nestedNodeIds = nestedNodeIds(compiledNodes);
        List<UUID> executionOrder = orderedNodeIds.stream()
                .map(nodesById::get)
                .filter(Objects::nonNull)
                .filter(CompiledNode::enabled)
                .map(CompiledNode::id)
                .filter(nodeId -> !nestedNodeIds.contains(nodeId))
                .toList();

        long disabledCount = compiledNodes.stream().filter(n -> !n.enabled()).count();
        if (disabledCount > 0) {
            log.debug("Nodos deshabilitados excluidos count={}", disabledCount);
        }
        if (!nestedNodeIds.isEmpty()) {
            log.debug("Nodos anidados en paralelo excluidos del orden principal count={}", nestedNodeIds.size());
        }

        List<CompiledNode> orderedNodes = orderedNodes(orderedNodeIds, compiledNodes, nodesById);
        String sourceHash = sourceHash(workflow, orderedNodeIds, compiledNodes);

        CompiledWorkflow compiled = new CompiledWorkflow(
                compiledWorkflowId(workflow, sourceHash),
                workflowId,
                workflow.getVersion(),
                "compile-service.v1",
                "compiled-workflow.v1",
                sourceHash,
                entryNodeId,
                trigger(workflow),
                executionOrder,
                orderedNodes,
                edges);

        log.info("Compilacion completada workflowId={}  pasos={} hash={} durationMs={}",
                workflowId, executionOrder.size(), sourceHash,
                System.currentTimeMillis() - start);
        return compiled;
    }

    private List<NodeResponse> fetchNodes(UUID workflowId) {
        ResponseEntity<List<NodeResponse>> response = workflowServiceProxy.getNodesByWorkflowId(workflowId);
        List<NodeResponse> nodes = response.getBody();
        if (nodes == null || nodes.isEmpty()) {
            throw new RuntimeException("No nodes found for workflow: " + workflowId);
        }
        return nodes;
    }

    private WorkflowResponse fetchWorkflow(UUID workflowId) {
        ResponseEntity<WorkflowResponse> response = workflowServiceProxy.findByWorkflowId(workflowId);
        WorkflowResponse workflow = response.getBody();
        if (workflow == null) {
            throw new RuntimeException("Workflow not found: " + workflowId);
        }
        return workflow;
    }

    private List<CompiledNode> normalizeParallelNodes(List<CompiledNode> nodes) {
        Map<UUID, CompiledNode> nodesById = indexNodes(nodes);
        List<CompiledNode> normalized = new ArrayList<>();
        for (CompiledNode node : nodes) {
            if (node.type() != CompiledNodeType.PARALLEL_EXECUTION_NODE) {
                normalized.add(node);
                continue;
            }
            List<UUID> executionNodes = uuidList(node.spec().get("executionNodes")).stream()
                    .map(nodesById::get)
                    .filter(Objects::nonNull)
                    .filter(CompiledNode::enabled)
                    .map(CompiledNode::id)
                    .toList();
            Map<String, Object> spec = new LinkedHashMap<>(node.spec());
            spec.put("executionNodes", executionNodes);
            normalized.add(new CompiledNode(
                    node.id(),
                    node.type(),
                    node.name(),
                    node.description(),
                    node.enabled(),
                    node.timeoutMs(),
                    node.retryPolicy(),
                    node.inputMapping(),
                    node.outputMapping(),
                    spec));
        }
        return normalized;
    }

    private ToolAttachmentResult attachToolNodesToAiNodes(
            List<CompiledNode> nodes,
            List<CompiledEdge> edges) {
        Map<UUID, CompiledNode> nodesById = indexNodes(nodes);
        Map<UUID, List<CompiledNode>> toolNodesByAiNode = new LinkedHashMap<>();
        Set<UUID> attachedToolNodeIds = new LinkedHashSet<>();

        for (CompiledEdge edge : edges) {
            if (!isToolAttachmentEdge(edge)) {
                continue;
            }
            CompiledNode aiNode = nodesById.get(edge.from());
            CompiledNode toolNode = nodesById.get(edge.to());
            if (aiNode == null || toolNode == null) {
                continue;
            }
            boolean validAttachment = aiNode.type() == CompiledNodeType.AI_NODE
                    && (toolNode.type() == CompiledNodeType.TOOL_NODE
                            || toolNode.type() == CompiledNodeType.RAG_NODE);
            if (!validAttachment) {
                log.warn("Arista de herramientas ignorada from={} type={} to={} type={}",
                        edge.from(), aiNode.type(), edge.to(), toolNode.type());
                continue;
            }
            attachedToolNodeIds.add(toolNode.id());
            if (!toolNode.enabled()) {
                continue;
            }
            toolNodesByAiNode.computeIfAbsent(aiNode.id(), ignored -> new ArrayList<>()).add(toolNode);
        }

        if (attachedToolNodeIds.isEmpty()) {
            return new ToolAttachmentResult(nodes, Set.of());
        }

        List<CompiledNode> result = new ArrayList<>();
        for (CompiledNode node : nodes) {
            if (attachedToolNodeIds.contains(node.id())) {
                continue;
            }
            List<CompiledNode> attachedTools = toolNodesByAiNode.getOrDefault(node.id(), List.of());
            if (attachedTools.isEmpty()) {
                result.add(node);
                continue;
            }
            Map<String, Object> spec = new LinkedHashMap<>(node.spec());
            spec.put("useTools", true);
            List<? extends Map<String, Object>> mcpTools = attachedTools.stream()
                    .filter(tool -> tool.type() == CompiledNodeType.TOOL_NODE)
                    .map(toolNode -> new LinkedHashMap<>(toolNode.spec()))
                    .toList();
            if (!mcpTools.isEmpty()) {
                spec.put("toolNodes", mcpTools);
            }
            // RAG nodes attached as tools: carry the node id so the LLM tool can
            // be named/audited, and expose retrieval settings to the executor.
            List<? extends Map<String, Object>> ragTools = attachedTools.stream()
                    .filter(tool -> tool.type() == CompiledNodeType.RAG_NODE)
                    .map(ragNode -> {
                        Map<String, Object> ragSpec = new LinkedHashMap<>(ragNode.spec());
                        ragSpec.put("nodeId", ragNode.id().toString());
                        return ragSpec;
                    })
                    .toList();
            if (!ragTools.isEmpty()) {
                spec.put("ragToolNodes", ragTools);
            }
            result.add(new CompiledNode(
                    node.id(),
                    node.type(),
                    node.name(),
                    node.description(),
                    node.enabled(),
                    node.timeoutMs(),
                    node.retryPolicy(),
                    node.inputMapping(),
                    node.outputMapping(),
                    spec));
        }

        log.debug("Tool nodes encapsulados en nodos IA count={}", attachedToolNodeIds.size());
        return new ToolAttachmentResult(result, attachedToolNodeIds);
    }

    private void validateToolNodeContracts(List<CompiledNode> nodes, List<CompiledEdge> edges) {
        Map<UUID, CompiledNode> nodesById = indexNodes(nodes);
        Map<UUID, Integer> attachmentCountsByToolNode = new LinkedHashMap<>();

        for (CompiledEdge edge : edges) {
            CompiledNode source = nodesById.get(edge.from());
            CompiledNode target = nodesById.get(edge.to());

            if (isToolAttachmentEdge(edge)) {
                if (source == null || target == null) {
                    continue;
                }
                boolean validAttachment = source.type() == CompiledNodeType.AI_NODE
                        && (target.type() == CompiledNodeType.TOOL_NODE
                                || target.type() == CompiledNodeType.RAG_NODE);
                if (!validAttachment) {
                    throw new IllegalStateException(
                            "TOOL_NODE/RAG_NODE solo puede adjuntarse desde un AI_NODE usando la relacion "
                                    + AI_TOOL_ATTACHMENT_LABEL + ". from=" + edge.from()
                                    + " type=" + source.type() + " to=" + edge.to()
                                    + " type=" + target.type());
                }
                attachmentCountsByToolNode.merge(target.id(), 1, Integer::sum);
                continue;
            }

            if (isEnabledToolNode(source) || isEnabledToolNode(target)) {
                throw new IllegalStateException(
                        "TOOL_NODE no es un paso ejecutable del workflow. Adjuntalo al puerto de herramientas "
                                + "de un AI_NODE o usa INTERNAL_TOOL_NODE para ejecucion deterministica.");
            }
        }

        nodes.stream()
                .filter(this::isEnabledToolNode)
                .forEach(node -> {
                    int count = attachmentCountsByToolNode.getOrDefault(node.id(), 0);
                    if (count == 0) {
                        throw new IllegalStateException(
                                "TOOL_NODE debe adjuntarse a exactamente un AI_NODE. nodeId=" + node.id());
                    }
                    if (count > 1) {
                        throw new IllegalStateException(
                                "TOOL_NODE no puede compartirse entre varios AI_NODE. nodeId=" + node.id());
                    }
                });
    }

    private boolean isEnabledToolNode(CompiledNode node) {
        return node != null && node.enabled() && node.type() == CompiledNodeType.TOOL_NODE;
    }

    private List<CompiledEdge> executionEdges(List<CompiledEdge> edges) {
        return edges.stream()
                .filter(edge -> !isToolAttachmentEdge(edge))
                .toList();
    }

    private boolean isToolAttachmentEdge(CompiledEdge edge) {
        return AI_TOOL_ATTACHMENT_LABEL.equals(edge.label())
                || AI_TOOL_ATTACHMENT_LABEL.equals(edge.condition());
    }

    private Map<UUID, CompiledNode> indexNodes(List<CompiledNode> nodes) {
        Map<UUID, CompiledNode> index = new LinkedHashMap<>();
        for (CompiledNode node : nodes) {
            index.put(node.id(), node);
        }
        return index;
    }

    private UUID entryNodeId(
            WorkflowResponse workflow,
            List<CompiledNode> nodes,
            List<CompiledEdge> edges) {
        for (CompiledNode node : nodes) {
            if (node.type() == CompiledNodeType.TRIGGER_NODE && node.enabled()) {
                return node.id();
            }
        }
        Set<UUID> targets = new HashSet<>();
        for (CompiledEdge edge : edges) {
            targets.add(edge.to());
        }
        for (UUID nodeId : sourceOrder(workflow, nodes)) {
            if (!targets.contains(nodeId)) {
                return nodeId;
            }
        }
        return nodes.isEmpty() ? null : nodes.getFirst().id();
    }

    private List<UUID> orderedNodeIds(
            WorkflowResponse workflow,
            List<CompiledNode> nodes,
            List<CompiledEdge> edges,
            UUID entryNodeId) {
        List<UUID> sourceOrder = sourceOrder(workflow, nodes);
        if (edges.isEmpty()) {
            return sourceOrder;
        }
        return topologicalOrder(sourceOrder, edges, entryNodeId);
    }

    private List<UUID> sourceOrder(WorkflowResponse workflow, List<CompiledNode> nodes) {
        Set<UUID> knownNodeIds = new LinkedHashSet<>();
        for (CompiledNode node : nodes) {
            knownNodeIds.add(node.id());
        }

        List<UUID> ordered = new ArrayList<>();
        if (workflow.getNodeIds() != null) {
            for (UUID nodeId : workflow.getNodeIds()) {
                if (knownNodeIds.contains(nodeId) && !ordered.contains(nodeId)) {
                    ordered.add(nodeId);
                }
            }
        }
        for (CompiledNode node : nodes) {
            if (!ordered.contains(node.id())) {
                ordered.add(node.id());
            }
        }
        return ordered;
    }

    private List<UUID> topologicalOrder(
            List<UUID> sourceOrder,
            List<CompiledEdge> edges,
            UUID entryNodeId) {
        Map<UUID, Integer> indegree = new LinkedHashMap<>();
        Map<UUID, List<UUID>> adjacency = new LinkedHashMap<>();
        for (UUID nodeId : sourceOrder) {
            indegree.put(nodeId, 0);
        }
        for (CompiledEdge edge : edges) {
            if (!indegree.containsKey(edge.from()) || !indegree.containsKey(edge.to())) {
                continue;
            }
            adjacency.computeIfAbsent(edge.from(), ignored -> new ArrayList<>()).add(edge.to());
            indegree.computeIfPresent(edge.to(), (ignored, current) -> current + 1);
        }

        ArrayDeque<UUID> queue = new ArrayDeque<>();
        if (entryNodeId != null && indegree.getOrDefault(entryNodeId, -1) == 0) {
            queue.add(entryNodeId);
        }
        for (UUID nodeId : sourceOrder) {
            if (!nodeId.equals(entryNodeId) && indegree.getOrDefault(nodeId, -1) == 0) {
                queue.add(nodeId);
            }
        }

        List<UUID> ordered = new ArrayList<>();
        while (!queue.isEmpty()) {
            UUID current = queue.remove();
            ordered.add(current);
            for (UUID child : adjacency.getOrDefault(current, List.of())) {
                Integer nextDegree = indegree.computeIfPresent(child, (ignored, degree) -> degree - 1);
                if (nextDegree != null && nextDegree == 0) {
                    queue.add(child);
                }
            }
        }
        return ordered.size() == sourceOrder.size() ? ordered : sourceOrder;
    }

    private List<CompiledNode> orderedNodes(
            List<UUID> orderedNodeIds,
            List<CompiledNode> nodes,
            Map<UUID, CompiledNode> nodesById) {
        List<CompiledNode> ordered = new ArrayList<>();
        Set<UUID> added = new HashSet<>();
        for (UUID nodeId : orderedNodeIds) {
            CompiledNode node = nodesById.get(nodeId);
            if (node != null && added.add(nodeId)) {
                ordered.add(node);
            }
        }
        for (CompiledNode node : nodes) {
            if (added.add(node.id())) {
                ordered.add(node);
            }
        }
        return ordered;
    }

    private Set<UUID> nestedNodeIds(List<CompiledNode> nodes) {
        Set<UUID> nested = new HashSet<>();
        for (CompiledNode node : nodes) {
            if (node.type() == CompiledNodeType.PARALLEL_EXECUTION_NODE) {
                nested.addAll(uuidList(node.spec().get("executionNodes")));
            }
        }
        return nested;
    }

    private List<CompiledEdge> compileEdges(Map<String, Object> adjacencyMatrix) {
        if (adjacencyMatrix == null || adjacencyMatrix.isEmpty()) {
            return List.of();
        }
        Object explicitEdges = adjacencyMatrix.get("edges");
        if (explicitEdges instanceof Iterable<?> edgeValues) {
            return compileExplicitEdges(edgeValues);
        }

        List<CompiledEdge> edges = new ArrayList<>();
        adjacencyMatrix.forEach((fromKey, value) -> {
            UUID from = uuidValue(fromKey);
            if (from == null || value == null) {
                return;
            }
            if (value instanceof Iterable<?> targets) {
                for (Object target : targets) {
                    appendEdge(edges, from, target, null);
                }
                return;
            }
            if (value instanceof Map<?, ?> targetMap) {
                targetMap.forEach((targetKey, edgeMetadata) -> appendEdge(edges, from, targetKey, edgeMetadata));
                return;
            }
            appendEdge(edges, from, value, null);
        });
        return edges;
    }

    private List<CompiledEdge> compileExplicitEdges(Iterable<?> edgeValues) {
        List<CompiledEdge> edges = new ArrayList<>();
        for (Object edgeValue : edgeValues) {
            if (!(edgeValue instanceof Map<?, ?> edgeMap)) {
                continue;
            }
            UUID from = uuidValue(edgeMap.get("from"));
            UUID to = uuidValue(edgeMap.get("to"));
            if (from != null && to != null) {
                edges.add(new CompiledEdge(
                        from,
                        to,
                        text(edgeMap.get("condition")),
                        text(edgeMap.get("label"))));
            }
        }
        return edges;
    }

    private void appendEdge(List<CompiledEdge> edges, UUID from, Object targetValue, Object metadata) {
        if (metadata instanceof Boolean enabled && !enabled) {
            return;
        }
        Object resolvedTarget = targetValue;
        Object resolvedMetadata = metadata;
        if (targetValue instanceof Map<?, ?> targetMap) {
            resolvedTarget = firstPresent(targetMap, "to", "target", "id");
            resolvedMetadata = targetMap;
        }
        UUID to = uuidValue(resolvedTarget);
        if (to == null) {
            return;
        }
        String condition = null;
        String label = null;
        if (resolvedMetadata instanceof Map<?, ?> metadataMap) {
            condition = text(metadataMap.get("condition"));
            label = text(metadataMap.get("label"));
        } else if (resolvedMetadata instanceof String metadataText && !metadataText.isBlank()) {
            condition = metadataText;
        }
        edges.add(new CompiledEdge(from, to, condition, label));
    }

    private Object firstPresent(Map<?, ?> values, String... keys) {
        for (String key : keys) {
            if (values.containsKey(key)) {
                return values.get(key);
            }
        }
        return null;
    }

    private Map<String, Object> trigger(WorkflowResponse workflow) {
        Map<String, Object> trigger = new LinkedHashMap<>();
        if (workflow.getTriggerType() != null) {
            trigger.put("triggerType", workflow.getTriggerType());
        }
        if (workflow.getCronExpression() != null) {
            trigger.put("cronExpression", workflow.getCronExpression());
        }
        return trigger;
    }

    private String sourceHash(
            WorkflowResponse workflow,
            List<UUID> orderedNodeIds,
            List<CompiledNode> compiledNodes) {
        return Integer.toHexString(Objects.hash(
                workflow.getId(),
                workflow.getVersion(),
                workflow.getAdjacencyMatrix(),
                orderedNodeIds,
                compiledNodes));
    }

    private UUID compiledWorkflowId(WorkflowResponse workflow, String sourceHash) {
        String source = workflow.getId() + ":" + workflow.getVersion() + ":" + sourceHash;
        return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
    }

    private UUID uuidValue(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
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

    private String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record ToolAttachmentResult(List<CompiledNode> nodes, Set<UUID> attachedToolNodeIds) {
    }
}
