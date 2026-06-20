package com.flabs.execution_service.runtime.agent;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import com.flabs.execution_service.model.compiled.NodeSpecs.CodeNodeSpec;
import com.flabs.execution_service.runtime.executor.SandboxExecutor;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class SandboxedCodeNodeAgent extends WorkflowNodeAgent {

    private final CodeNodeSpec spec;
    private final SandboxExecutor executor;

    public SandboxedCodeNodeAgent(
            String name,
            String description,
            java.util.UUID nodeId,
            java.time.Duration timeout,
            CodeNodeSpec spec,
            SandboxExecutor executor) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            Map<String, Object> inputs = readInputs(ctx, spec.inputKeys());
            SandboxExecutor.ExecutionRequest request = new SandboxExecutor.ExecutionRequest(
                    nodeId,
                    spec.language(),
                    spec.content(),
                    inputs,
                    timeout,
                    spec.sandboxPolicy());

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
