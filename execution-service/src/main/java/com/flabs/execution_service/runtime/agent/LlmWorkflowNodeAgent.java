package com.flabs.execution_service.runtime.agent;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.InvocationContext;
import com.google.adk.agents.LlmAgent;
import com.google.adk.events.Event;
import com.google.adk.tools.BaseToolset;

import io.reactivex.rxjava3.core.Flowable;

public class LlmWorkflowNodeAgent extends WorkflowNodeAgent {

    private final String model;
    private final String instructions;
    private final String outputKey;
    private final List<BaseToolset> toolsets;

    public LlmWorkflowNodeAgent(
            String name,
            String description,
            UUID nodeId,
            Duration timeout,
            String model,
            String instructions,
            String outputKey,
            List<BaseToolset> toolsets) {
        super(name, description, nodeId, timeout);
        this.model = model;
        this.instructions = instructions == null ? "" : instructions;
        this.outputKey = outputKey;
        this.toolsets = toolsets == null ? List.of() : List.copyOf(toolsets);
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        WorkflowStateContract.refresh(ctx.session().state());
        LlmAgent.Builder builder = LlmAgent.builder()
                .name(name())
                .description(description())
                .instruction(renderTemplate(ctx))
                .model(model);
        if (!toolsets.isEmpty()) {
            builder.tools(toolsets);
        }
        if (outputKey != null && !outputKey.isBlank()) {
            builder.outputKey(outputKey);
        }
        LlmAgent delegate = builder.build();
        return delegate.runAsync(ctx)
                .concatWith(Flowable.defer(() -> {
                    if (outputKey == null || outputKey.isBlank()) {
                        return Flowable.empty();
                    }
                    Object output = ctx.session().state().get(outputKey);
                    if (output == null) {
                        return Flowable.empty();
                    }
                    return Flowable.just(successEvent(ctx, outputKey, output, 0));
                }));
    }

    private String renderTemplate(InvocationContext ctx) {
        return WorkflowStateContract.renderTemplate(instructions, ctx.session().state());
    }
}
