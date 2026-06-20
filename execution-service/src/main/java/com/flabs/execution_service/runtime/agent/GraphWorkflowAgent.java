package com.flabs.execution_service.runtime.agent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.CompiledEdge;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;

import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

public class GraphWorkflowAgent extends BaseAgent {

    private static final SpelExpressionParser SPEL = new SpelExpressionParser();

    private final UUID entryNodeId;
    private final Map<UUID, BaseAgent> agentsByNodeId;
    private final Map<UUID, List<CompiledEdge>> edgesByFrom;
    private final List<UUID> fallbackOrder;

    public GraphWorkflowAgent(
            String name,
            String description,
            UUID entryNodeId,
            Map<UUID, BaseAgent> agentsByNodeId,
            Map<UUID, List<CompiledEdge>> edgesByFrom,
            List<UUID> fallbackOrder) {
        super(name, description, List.copyOf(agentsByNodeId.values()), null, null);
        this.entryNodeId = entryNodeId;
        this.agentsByNodeId = Map.copyOf(agentsByNodeId);
        this.edgesByFrom = Map.copyOf(edgesByFrom);
        this.fallbackOrder = List.copyOf(fallbackOrder);
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        UUID resumeNodeId = resumeNodeId(ctx.session().state());
        if (edgesByFrom.isEmpty() || entryNodeId == null) {
            int startIndex = resumeNodeId == null ? 0 : Math.max(0, fallbackOrder.indexOf(resumeNodeId));
            return runSequential(ctx, fallbackOrder, startIndex);
        }
        UUID startNodeId = resumeNodeId == null ? entryNodeId : resumeNodeId;
        return runFromNode(ctx, startNodeId, new LinkedHashSet<>());
    }

    @Override
    protected Flowable<Event> runLiveImpl(InvocationContext ctx) {
        return runAsyncImpl(ctx);
    }

    private Flowable<Event> runSequential(InvocationContext ctx, List<UUID> order, int index) {
        if (index >= order.size() || waitingForHuman(ctx.session().state())) {
            return Flowable.empty();
        }
        BaseAgent agent = agentsByNodeId.get(order.get(index));
        if (agent == null) {
            return runSequential(ctx, order, index + 1);
        }
        return agent.runAsync(ctx)
                .concatWith(Flowable.defer(() -> runSequential(ctx, order, index + 1)));
    }

    private Flowable<Event> runFromNode(InvocationContext ctx, UUID nodeId, Set<UUID> visited) {
        if (nodeId == null || visited.contains(nodeId)) {
            return Flowable.empty();
        }
        BaseAgent agent = agentsByNodeId.get(nodeId);
        if (agent == null) {
            return Flowable.empty();
        }
        visited.add(nodeId);

        return agent.runAsync(ctx)
                .concatWith(Flowable.defer(() -> {
                    UUID next = resolveNext(nodeId, ctx.session().state());
                    return runFromNode(ctx, next, visited);
                }));
    }

    private UUID resolveNext(UUID fromNodeId, Map<String, Object> state) {
        if (waitingForHuman(state)) {
            return null;
        }
        List<CompiledEdge> outgoing = edgesByFrom.getOrDefault(fromNodeId, List.of());
        if (outgoing.isEmpty()) return null;

        // Conditional edges take priority
        for (CompiledEdge edge : outgoing) {
            if (edge.condition() != null && !edge.condition().isBlank()) {
                if (evaluateCondition(edge.condition(), state)) {
                    return edge.to();
                }
            }
        }
        // Fall back to first unconditional edge
        for (CompiledEdge edge : outgoing) {
            if (edge.condition() == null || edge.condition().isBlank()) {
                return edge.to();
            }
        }
        return null;
    }

    private boolean waitingForHuman(Map<String, Object> state) {
        return "WAITING_FOR_HUMAN".equals(state.get("__workflow.status"));
    }

    private UUID resumeNodeId(Map<String, Object> state) {
        Object value = state.get("__workflow.resume_from_node_id");
        if (value instanceof UUID uuid) {
            return agentsByNodeId.containsKey(uuid) ? uuid : null;
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                UUID uuid = UUID.fromString(text);
                return agentsByNodeId.containsKey(uuid) ? uuid : null;
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private boolean evaluateCondition(String condition, Map<String, Object> state) {
        try {
            WorkflowStateContract.refresh(state);
            StandardEvaluationContext ctx = new StandardEvaluationContext();
            ctx.setVariable("state", state);
            ctx.setVariable("input", state.get(WorkflowStateContract.INPUT));
            ctx.setVariable("inputs", state.get(WorkflowStateContract.INPUTS));
            ctx.setVariable("nodes", state.get(WorkflowStateContract.NODES));
            ctx.setVariable("workflow", state.get(WorkflowStateContract.WORKFLOW));
            ctx.setVariable("trigger", state.get(WorkflowStateContract.TRIGGER));
            Expression expr = SPEL.parseExpression(condition);
            Object result = expr.getValue(ctx);
            if (result instanceof Boolean b) return b;
            if (result instanceof String s) return matchesAnyRoute(s, state);
            return result != null;
        } catch (Exception ignored) {
            // SpEL parse/eval failed — treat condition as a literal route label
        }
        return matchesAnyRoute(condition, state);
    }

    // Checks if any state key ending in ".route" has a value equal to routeName.
    // Decision nodes store their selected route as "{resultKey}.route".
    private boolean matchesAnyRoute(String routeName, Map<String, Object> state) {
        return state.entrySet().stream()
                .filter(e -> e.getKey().endsWith(".route"))
                .anyMatch(e -> routeName.equals(e.getValue()));
    }
}
