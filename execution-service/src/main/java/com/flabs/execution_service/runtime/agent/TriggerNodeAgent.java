package com.flabs.execution_service.runtime.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.NodeSpecs.TriggerNodeSpec;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;

public class TriggerNodeAgent extends WorkflowNodeAgent {

    private final TriggerNodeSpec spec;

    public TriggerNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            TriggerNodeSpec spec) {
        super(name, description, nodeId, timeout);
        this.spec = spec;
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            Map<String, Object> delta = new LinkedHashMap<>();
            String payloadKey = spec == null ? null : spec.payloadKey();

            if (payloadKey != null && !payloadKey.isBlank()) {
                Map<String, Object> state = ctx.session().state();
                Object existing = state.get(payloadKey);

                if (existing instanceof Map<?, ?> payloadMap) {
                    // Flatten nested payload map into dot-notation state keys
                    payloadMap.forEach((k, v) -> {
                        if (k != null && v != null) {
                            delta.put(payloadKey + "." + k, v);
                        }
                    });
                } else if (existing == null) {
                    delta.put(payloadKey, Map.of());
                }

                // For each declared input, also look at top-level state keys
                // so callers can send {"repositoryName":"x"} instead of {"trigger.payload":{"repositoryName":"x"}}
                Object inputsObj = spec == null ? null : spec.configuration().get("inputs");
                if (inputsObj instanceof List<?> inputList) {
                    inputList.forEach(input -> {
                        if (!(input instanceof String inputName)) return;
                        String flatKey = payloadKey + "." + inputName;
                        if (!delta.containsKey(flatKey) && !state.containsKey(flatKey)) {
                            Object value = state.get(inputName);
                            if (value != null) {
                                delta.put(flatKey, value);
                            }
                        }
                    });
                }
            }

            String triggerType = spec == null ? "UNKNOWN" : spec.triggerType();
            String outputKey = payloadKey == null || payloadKey.isBlank() ? "trigger.payload" : payloadKey;
            Object output = delta.containsKey(outputKey)
                    ? delta.get(outputKey)
                    : ctx.session().state().getOrDefault(outputKey, Map.of());
            delta.put("nodes", WorkflowStateContract.nodesWithOutput(
                    ctx.session().state(),
                    nodeId,
                    outputKey,
                    output,
                    0));
            return Flowable.just(stateEvent(ctx, "node=" + nodeId + " status=ok trigger=" + triggerType, delta));
        });
    }
}
