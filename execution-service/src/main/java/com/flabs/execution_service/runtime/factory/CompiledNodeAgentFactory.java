package com.flabs.execution_service.runtime.factory;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledEdge;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.runtime.agent.GraphWorkflowAgent;
import com.flabs.execution_service.runtime.executor.DecisionEvaluator;
import com.flabs.execution_service.runtime.executor.HumanInputExecutor;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.flabs.execution_service.runtime.executor.SandboxExecutor;
import com.flabs.execution_service.runtime.executor.ToolExecutor;
import com.flabs.execution_service.runtime.executor.TransformationExecutor;
import com.flabs.execution_service.runtime.executor.UnsupportedNodeExecutors;
import com.google.adk.agents.BaseAgent;

public class CompiledNodeAgentFactory {

    private static final Logger log = LoggerFactory.getLogger(CompiledNodeAgentFactory.class);

    private final ObjectMapper objectMapper;
    private final Map<CompiledNodeType, CompiledNodeAdkFactory> factoriesByType;

    public CompiledNodeAgentFactory() {
        this(new ObjectMapper(), new UnsupportedNodeExecutors());
    }

    public CompiledNodeAgentFactory(ObjectMapper objectMapper, UnsupportedNodeExecutors executors) {
        this(
                objectMapper,
                executors,
                executors,
                executors,
                executors,
                executors,
                executors,
                null);
    }

    public CompiledNodeAgentFactory(
            ObjectMapper objectMapper,
            SandboxExecutor sandboxExecutor,
            ToolExecutor toolExecutor,
            TransformationExecutor transformationExecutor,
            DecisionEvaluator decisionEvaluator,
            RagExecutor ragExecutor,
            HumanInputExecutor humanInputExecutor) {
        this(
                objectMapper,
                sandboxExecutor,
                toolExecutor,
                transformationExecutor,
                decisionEvaluator,
                ragExecutor,
                humanInputExecutor,
                null);
    }

    public CompiledNodeAgentFactory(
            ObjectMapper objectMapper,
            SandboxExecutor sandboxExecutor,
            ToolExecutor toolExecutor,
            TransformationExecutor transformationExecutor,
            DecisionEvaluator decisionEvaluator,
            RagExecutor ragExecutor,
            HumanInputExecutor humanInputExecutor,
            String defaultLlmModel) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.factoriesByType = indexFactories(defaultFactories(
                sandboxExecutor,
                toolExecutor,
                transformationExecutor,
                decisionEvaluator,
                ragExecutor,
                humanInputExecutor,
                defaultLlmModel));
    }

    public CompiledNodeAgentFactory(
            ObjectMapper objectMapper,
            List<CompiledNodeAdkFactory> nodeFactories) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.factoriesByType = indexFactories(nodeFactories);
    }

    public BaseAgent createWorkflowAgent(CompiledWorkflow workflow) {
        Objects.requireNonNull(workflow, "workflow is required");
        log.debug("Construyendo agente de workflow workflowId={} nodos={} entryNodeId={}",
                workflow.workflowId(), workflow.executionOrder().size(), workflow.entryNodeId());
        Map<UUID, CompiledNode> nodesById = indexNodes(workflow.nodes());
        Map<UUID, BaseAgent> cache = new HashMap<>();
        Map<UUID, BaseAgent> agentsByNodeId = new LinkedHashMap<>();

        for (UUID nodeId : workflow.executionOrder()) {
            CompiledNode node = nodesById.get(nodeId);
            if (node != null) {
                agentsByNodeId.put(nodeId, createAgent(node, nodesById, cache));
            }
        }

        Map<UUID, List<CompiledEdge>> edgesByFrom = workflow.edges().stream()
                .collect(Collectors.groupingBy(CompiledEdge::from));

        UUID entryNodeId = workflow.entryNodeId() != null
                ? workflow.entryNodeId()
                : (workflow.executionOrder().isEmpty() ? null : workflow.executionOrder().get(0));

        return new GraphWorkflowAgent(
                "workflow_" + workflow.workflowId(),
                "Compiled workflow " + workflow.workflowId(),
                entryNodeId,
                agentsByNodeId,
                edgesByFrom,
                workflow.executionOrder());
    }

    public BaseAgent createAgent(CompiledNode node) {
        return createAgent(node, Map.of(node.id(), node), new HashMap<>());
    }

    private BaseAgent createAgent(
            CompiledNode node,
            Map<UUID, CompiledNode> nodesById,
            Map<UUID, BaseAgent> cache) {
        BaseAgent cached = cache.get(node.id());
        if (cached != null) {
            return cached;
        }
        BaseAgent created = createAgentUncached(node, nodesById, cache);
        cache.put(node.id(), created);
        return created;
    }

    private BaseAgent createAgentUncached(
            CompiledNode node,
            Map<UUID, CompiledNode> nodesById,
            Map<UUID, BaseAgent> cache) {
        log.debug("Instanciando agente nodeId={} type={} name='{}'", node.id(), node.type(), node.name());

        CompiledNodeAdkFactory nodeFactory = factoriesByType.get(node.type());
        if (nodeFactory == null) {
            throw new IllegalStateException("No ADK factory configured for node type " + node.type());
        }
        NodeAgentFactoryContext context = new NodeAgentFactoryContext(
                objectMapper,
                nodesById,
                child -> createAgent(child, nodesById, cache));
        return nodeFactory.create(node, context);
    }

    private Map<UUID, CompiledNode> indexNodes(List<CompiledNode> nodes) {
        Map<UUID, CompiledNode> index = new LinkedHashMap<>();
        for (CompiledNode node : nodes) {
            index.put(node.id(), node);
        }
        return index;
    }

    private Map<CompiledNodeType, CompiledNodeAdkFactory> indexFactories(
            List<CompiledNodeAdkFactory> nodeFactories) {
        Objects.requireNonNull(nodeFactories, "nodeFactories is required");
        Map<CompiledNodeType, CompiledNodeAdkFactory> index = new EnumMap<>(CompiledNodeType.class);
        for (CompiledNodeAdkFactory nodeFactory : nodeFactories) {
            Objects.requireNonNull(nodeFactory, "nodeFactories cannot contain null values");
            CompiledNodeAdkFactory previous = index.put(nodeFactory.nodeType(), nodeFactory);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate ADK factory for node type " + nodeFactory.nodeType());
            }
        }
        return Map.copyOf(index);
    }

    private List<CompiledNodeAdkFactory> defaultFactories(
            SandboxExecutor sandboxExecutor,
            ToolExecutor toolExecutor,
            TransformationExecutor transformationExecutor,
            DecisionEvaluator decisionEvaluator,
            RagExecutor ragExecutor,
            HumanInputExecutor humanInputExecutor,
            String defaultLlmModel) {
        return List.of(
                new LlmNodeAdkFactory(defaultLlmModel),
                new SandboxedCodeNodeAdkFactory(sandboxExecutor),
                new DecisionNodeAdkFactory(decisionEvaluator),
                new HumanInTheLoopNodeAdkFactory(humanInputExecutor),
                new ParallelExecutionNodeAdkFactory(),
                new RagNodeAdkFactory(ragExecutor),
                new InternalToolNodeAdkFactory(toolExecutor),
                new TransformationNodeAdkFactory(transformationExecutor),
                new TriggerNodeAdkFactory(),
                new UnsupportedWorkflowAgentNodeAdkFactory());
    }
}
