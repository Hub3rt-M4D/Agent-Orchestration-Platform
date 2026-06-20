package com.flabs.execution_service.runtime.agent;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.flabs.execution_service.model.compiled.NodeSpecs.HumanInTheLoopNodeSpec;
import com.flabs.execution_service.runtime.executor.HumanInputExecutor;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class HumanInTheLoopNodeAgent extends WorkflowNodeAgent {

    private final HumanInTheLoopNodeSpec spec;
    private final HumanInputExecutor executor;

    public HumanInTheLoopNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            HumanInTheLoopNodeSpec spec,
            HumanInputExecutor executor) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            Object resumedAnswer = ctx.session().state().get(spec.outputKey());
            if (resumedAnswer != null) {
                return Flowable.just(successEvent(ctx, spec.outputKey(), resumedAnswer, 0));
            }

            Duration waitTimeout = spec.timeoutSec() > 0
                    ? Duration.ofMillis((long) (spec.timeoutSec() * 1_000))
                    : timeout;
            UUID workflowId = workflowId(ctx.session().state().get("__workflow.id"));
            WorkflowStateContract.refresh(ctx.session().state());
            HumanInputExecutor.HumanInputRequest request = new HumanInputExecutor.HumanInputRequest(
                    workflowId,
                    nodeId,
                    spec.outputKey(),
                    ctx.userId(),
                    ctx.session().id(),
                    new LinkedHashMap<>(ctx.session().state()),
                    WorkflowStateContract.renderTemplate(spec.userPrompt(), ctx.session().state()),
                    spec.answerType(),
                    spec.answerOptions(),
                    waitTimeout,
                    spec.timeoutAction(),
                    spec.defaultAnswer(),
                    spec.assignedRole(),
                    spec.assignedUserId());

            return Flowable.fromCallable(() -> executor.requestInput(request))
                    .subscribeOn(Schedulers.io())
                    .timeout(waitTimeout.toMillis() + 2_000, TimeUnit.MILLISECONDS)
                    .map(result -> {
                        Object status = result.metadata() == null ? null : result.metadata().get("status");
                        if ("WAITING_FOR_HUMAN".equals(status)) {
                            return waitingEvent(ctx, result);
                        }
                        return result.success()
                                ? successEvent(ctx, spec.outputKey(), result.answer(), result.durationMillis())
                                : failureEvent(ctx, "error", result.errorMessage());
                    })
                    .onErrorReturn(error -> failureEvent(ctx, "timeout", error.getClass().getSimpleName()));
        });
    }

    private Event waitingEvent(InvocationContext ctx, HumanInputExecutor.HumanInputResult result) {
        Map<String, Object> delta = new LinkedHashMap<>();
        Object taskId = result.metadata().get("taskId");
        delta.put("__workflow.status", "WAITING_FOR_HUMAN");
        if (taskId != null) {
            delta.put("__human_task_id", taskId);
        }
        delta.put("__human_task_node_id", nodeId.toString());
        delta.put("workflow.output", "Workflow pausado esperando respuesta humana.");
        return stateEvent(
                ctx,
                "node=" + nodeId + " status=waiting_human taskId=" + taskId,
                delta);
    }

    private UUID workflowId(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }
}
