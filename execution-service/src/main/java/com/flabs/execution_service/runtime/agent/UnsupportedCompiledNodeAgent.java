package com.flabs.execution_service.runtime.agent;

import java.util.UUID;

import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;

public class UnsupportedCompiledNodeAgent extends WorkflowNodeAgent {

    private final String reason;

    public UnsupportedCompiledNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            String reason) {
        super(name, description, nodeId, timeout);
        this.reason = reason;
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.just(failureEvent(ctx, "unsupported", reason));
    }
}
