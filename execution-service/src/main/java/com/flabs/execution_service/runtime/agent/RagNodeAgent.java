package com.flabs.execution_service.runtime.agent;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.flabs.execution_service.model.compiled.NodeSpecs.RagNodeSpec;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class RagNodeAgent extends WorkflowNodeAgent {

    private final RagNodeSpec spec;
    private final RagExecutor executor;

    public RagNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            RagNodeSpec spec,
            RagExecutor executor) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            Object queryValue = ctx.session().state().get(spec.queryKey());
            String query = queryValue == null ? "" : String.valueOf(queryValue);
            if (query.isBlank()) {
                // No explicit query wired into the node (queryKey unpopulated):
                // fall back to the workflow's user question so a Trigger → RAG
                // → AI flow works without extra configuration.
                Object userMessage = ctx.session().state().get("user.message");
                query = userMessage == null ? "" : String.valueOf(userMessage);
            }
            RagExecutor.RagRequest request = new RagExecutor.RagRequest(
                    nodeId,
                    query,
                    spec.topK(),
                    spec.similarityThreshold(),
                    spec.reranker(),
                    spec.chunkOverlap(),
                    spec.scopePermissions(),
                    timeout);

            return Flowable.fromCallable(() -> executor.retrieve(request))
                    .subscribeOn(Schedulers.io())
                    .timeout(timeout.toMillis() + 2_000, TimeUnit.MILLISECONDS)
                    .map(result -> result.success()
                            ? successEvent(ctx, spec.outputKey(), result.output(), result.durationMillis())
                            : failureEvent(ctx, "error", result.errorMessage()))
                    .onErrorReturn(error -> failureEvent(ctx, "rpc_error", error.getClass().getSimpleName()));
        });
    }
}
