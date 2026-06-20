package com.flabs.execution_service.runtime.agent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.NodeSpecs.DecisionNodeSpec;
import com.flabs.execution_service.runtime.executor.DecisionEvaluator;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;

public class DecisionNodeAgent extends WorkflowNodeAgent {

    private final DecisionNodeSpec spec;
    private final DecisionEvaluator evaluator;

    public DecisionNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            DecisionNodeSpec spec,
            DecisionEvaluator evaluator) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.evaluator = Objects.requireNonNull(evaluator, "evaluator is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            WorkflowStateContract.refresh(ctx.session().state());
            String resultKey = spec.resultKey() == null || spec.resultKey().isBlank()
                    ? "decision." + nodeId
                    : spec.resultKey();

            Object forced = ctx.session().state().get("_force_route");
            if (forced instanceof String route && !route.isBlank()) {
                Map<String, Object> delta = new LinkedHashMap<>();
                delta.put(resultKey + ".matched", true);
                delta.put(resultKey + ".route", route);
                delta.put(resultKey + ".value", route);
                delta.put("nodes", WorkflowStateContract.nodesWithOutput(
                        ctx.session().state(),
                        nodeId,
                        resultKey,
                        decisionOutput(true, route, route),
                        0));
                return Flowable.just(stateEvent(ctx, "node=" + nodeId + " status=ok decision=" + route + " (forced)", delta));
            }

            return Flowable.fromCallable(() -> evaluator.evaluate(
                            new DecisionEvaluator.DecisionRequest(
                                    nodeId,
                                    spec.expression(),
                                    spec.mode(),
                                    new LinkedHashMap<>(ctx.session().state()))))
                    .map(result -> {
                        if (result.errorMessage() != null && !result.errorMessage().isBlank()) {
                            return failureEvent(ctx, "error", result.errorMessage());
                        }
                        Map<String, Object> delta = new LinkedHashMap<>();
                        delta.put(resultKey + ".matched", result.matched());
                        delta.put(resultKey + ".route", result.selectedRoute());
                        delta.put(resultKey + ".value", result.value());
                        delta.put("nodes", WorkflowStateContract.nodesWithOutput(
                                ctx.session().state(),
                                nodeId,
                                resultKey,
                                decisionOutput(result.matched(), result.selectedRoute(), result.value()),
                                0));
                        return stateEvent(ctx, "node=" + nodeId + " status=ok decision=" + result.selectedRoute(), delta);
                    })
                    .onErrorReturn(error -> failureEvent(ctx, "error", error.getClass().getSimpleName()));
        });
    }

    private Map<String, Object> decisionOutput(boolean matched, String route, Object value) {
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("matched", matched);
        if (route != null) {
            output.put("route", route);
        }
        if (value != null) {
            output.put("value", value);
        }
        return output;
    }
}
