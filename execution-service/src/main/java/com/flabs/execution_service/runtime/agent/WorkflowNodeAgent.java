package com.flabs.execution_service.runtime.agent;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;
import com.google.adk.events.EventActions;
import com.google.genai.types.Content;
import com.google.genai.types.Part;

abstract class WorkflowNodeAgent extends BaseAgent {

    protected final UUID nodeId;
    protected final Duration timeout;

    protected WorkflowNodeAgent(String name, String description, UUID nodeId, Duration timeout) {
        super(name, description, List.of(), null, null);
        this.nodeId = nodeId;
        this.timeout = timeout;
    }

    protected Map<String, Object> readInputs(InvocationContext ctx, List<String> inputKeys) {
        Map<String, Object> state = ctx.session().state();
        if (inputKeys == null || inputKeys.isEmpty()) {
            return WorkflowStateContract.standardInputs(state);
        }
        Map<String, Object> inputs = new LinkedHashMap<>(WorkflowStateContract.standardInputs(state));
        for (String key : inputKeys) {
            if (key != null && !key.isBlank()) {
                inputs.put(key, WorkflowStateContract.resolve(state, key));
            }
        }
        return inputs;
    }

    protected Map<String, Object> readMappedInputs(
            InvocationContext ctx,
            Map<String, String> inputMapping) {
        Map<String, Object> state = ctx.session().state();
        WorkflowStateContract.refresh(state);
        Map<String, Object> inputs = new LinkedHashMap<>();
        if (inputMapping == null || inputMapping.isEmpty()) {
            return inputs;
        }
        inputMapping.forEach((argumentName, stateKey) -> {
            Object value = WorkflowStateContract.resolve(state, stateKey);
            if (value == null) {
                return;
            }
            if (value instanceof String text && text.isBlank()) {
                return;
            }
            inputs.put(argumentName, value);
        });
        return inputs;
    }

    protected Event stateEvent(
            InvocationContext ctx,
            String status,
            Map<String, Object> stateDelta) {
        return textEvent(ctx, status, stateDelta);
    }

    protected Event textEvent(
            InvocationContext ctx,
            String text,
            Map<String, Object> stateDelta) {
        Map<String, Object> delta = new LinkedHashMap<>();
        if (stateDelta != null) {
            stateDelta.forEach((key, value) -> {
                if (key != null && value != null) {
                    delta.put(key, value);
                }
            });
        }
        if (!delta.isEmpty()) {
            ctx.session().state().putAll(delta);
        }
        WorkflowStateContract.refresh(ctx.session().state());

        return Event.builder()
                .id(Event.generateEventId())
                .invocationId(ctx.invocationId())
                .author(name())
                .branch(ctx.branch().orElse(null))
                .actions(EventActions.builder().stateDelta(delta).build())
                .content(Content.fromParts(Part.fromText(text)))
                .build();
    }

    protected Event successEvent(
            InvocationContext ctx,
            String outputKey,
            Object output,
            long durationMillis) {
        Map<String, Object> delta = new LinkedHashMap<>();
        if (outputKey != null && !outputKey.isBlank()) {
            delta.put(outputKey, output);
        }
        delta.put("nodes", WorkflowStateContract.nodesWithOutput(
                ctx.session().state(),
                nodeId,
                outputKey,
                output,
                durationMillis));
        return stateEvent(
                ctx,
                "node=" + nodeId + " status=ok durationMs=" + durationMillis,
                delta);
    }

    protected Event failureEvent(InvocationContext ctx, String status, String message) {
        String detail = message == null || message.isBlank() ? "" : " message=" + message;
        return stateEvent(
                ctx,
                "node=" + nodeId + " status=" + status + detail,
                Map.of("nodes", WorkflowStateContract.nodesWithStatus(
                        ctx.session().state(),
                        nodeId,
                        status,
                        message)));
    }

    @Override
    protected io.reactivex.rxjava3.core.Flowable<Event> runLiveImpl(InvocationContext ctx) {
        return runAsyncImpl(ctx);
    }
}
