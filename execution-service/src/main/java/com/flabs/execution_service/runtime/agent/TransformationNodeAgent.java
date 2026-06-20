package com.flabs.execution_service.runtime.agent;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.flabs.execution_service.model.compiled.NodeSpecs.TransformationNodeSpec;
import com.flabs.execution_service.runtime.executor.TransformationExecutor;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class TransformationNodeAgent extends WorkflowNodeAgent {

    private final TransformationNodeSpec spec;
    private final TransformationExecutor executor;

    public TransformationNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            TransformationNodeSpec spec,
            TransformationExecutor executor) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            Map<String, Object> inputs = readInputs(ctx, spec.inputKeys());
            TransformationExecutor.TransformationRequest request =
                    new TransformationExecutor.TransformationRequest(
                            nodeId,
                            spec.transformationType(),
                            spec.expression(),
                            inputs,
                            spec.inputSchema(),
                            spec.outputSchema(),
                            timeout);

            return Flowable.fromCallable(() -> executor.execute(request))
                    .subscribeOn(Schedulers.io())
                    .timeout(timeout.toMillis() + 2_000, TimeUnit.MILLISECONDS)
                    .map(result -> result.success()
                            ? successEvent(ctx, spec.outputKey(), result.output(), result.durationMillis())
                            : failureEvent(ctx, "error", result.errorMessage()))
                    .onErrorReturn(error -> failureEvent(ctx, "rpc_error", error.getClass().getSimpleName()));
        });
    }
}
