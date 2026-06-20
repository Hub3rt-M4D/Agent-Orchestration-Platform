package com.flabs.execution_service.runtime.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.flabs.execution_service.model.compiled.NodeSpecs.InternalToolNodeSpec;
import com.flabs.execution_service.runtime.executor.ToolExecutor;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.google.adk.agents.InvocationContext;
import com.google.adk.events.Event;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class InternalToolNodeAgent extends WorkflowNodeAgent {

    private static final Map<String, List<String>> REQUIRED_ARGUMENTS = Map.ofEntries(
            Map.entry("create_repository", List.of("name")),
            Map.entry("create_issue", List.of("project_id", "title")),
            Map.entry("create_branch", List.of("project_id", "name", "ref")),
            Map.entry("get_file_contents", List.of("project_id", "file_path")),
            Map.entry("list_issues", List.of("project_id")),
            Map.entry("list_branches", List.of("project_id")),
            Map.entry("get_email", List.of("id")),
            Map.entry("send_email", List.of("to", "subject", "body")),
            Map.entry("delete_email", List.of("id")),
            Map.entry("get_calendar_event", List.of("id")),
            Map.entry("create_calendar_event", List.of("subject", "start_date_time", "end_date_time")),
            Map.entry("update_calendar_event", List.of("id")),
            Map.entry("delete_calendar_event", List.of("id")),
            Map.entry("list_team_channels", List.of("team_id")),
            Map.entry("send_channel_message", List.of("team_id", "channel_id", "content")),
            Map.entry("list_channel_messages", List.of("team_id", "channel_id")),
            Map.entry("send_chat_message", List.of("chat_id", "content")),
            Map.entry("list_chat_messages", List.of("chat_id")),
            Map.entry("get_drive_file", List.of("id")),
            Map.entry("delete_drive_file", List.of("id")),
            Map.entry("search_users", List.of("q")));

    private final InternalToolNodeSpec spec;
    private final ToolExecutor executor;

    public InternalToolNodeAgent(
            String name,
            String description,
            UUID nodeId,
            java.time.Duration timeout,
            InternalToolNodeSpec spec,
            ToolExecutor executor) {
        super(name, description, nodeId, timeout);
        this.spec = Objects.requireNonNull(spec, "spec is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    @Override
    protected Flowable<Event> runAsyncImpl(InvocationContext ctx) {
        return Flowable.defer(() -> {
            if (isMissing(spec.application())) {
                return Flowable.just(failureEvent(
                        ctx,
                        "configuration_error",
                        "El nodo Tool Execution no tiene aplicacion configurada."));
            }
            if (isMissing(spec.toolName())) {
                return Flowable.just(failureEvent(
                        ctx,
                        "configuration_error",
                        "El nodo Tool Execution no tiene herramienta configurada."));
            }

            Map<String, Object> arguments = readToolArguments(ctx);
            List<String> missingArguments = missingRequiredArguments(arguments);
            if (!missingArguments.isEmpty()) {
                return Flowable.just(failureEvent(
                        ctx,
                        "missing_input",
                        "Faltan parametros obligatorios para " + spec.toolName() + ": "
                                + String.join(", ", missingArguments)));
            }

            ToolExecutor.ToolRequest request = new ToolExecutor.ToolRequest(
                    nodeId,
                    spec.application(),
                    spec.toolName(),
                    arguments,
                    timeout);

            return Flowable.fromCallable(() -> executor.execute(request))
                    .subscribeOn(Schedulers.io())
                    .timeout(timeout.toMillis() + 2_000, TimeUnit.MILLISECONDS)
                    .map(result -> result.success()
                            ? toolSuccessEvent(ctx, result)
                            : failureEvent(ctx, "error", result.errorMessage()))
                    .onErrorReturn(error -> failureEvent(ctx, "rpc_error", error.getClass().getSimpleName()));
        });
    }

    private Map<String, Object> readToolArguments(InvocationContext ctx) {
        Map<String, Object> arguments = new LinkedHashMap<>(readMappedInputs(ctx, spec.inputMapping()));
        spec.inputMapping().forEach((argumentName, stateKey) -> {
            if (arguments.containsKey(argumentName) || stateKey == null || stateKey.isBlank()) {
                return;
            }
            if ("visibility".equals(argumentName) && isVisibilityLiteral(stateKey)) {
                arguments.put(argumentName, stateKey);
            }
        });
        addAliasIfPresent(ctx, arguments, "name", "project_name");
        addAliasIfPresent(ctx, arguments, "description", "project_description");
        if ("create_repository".equals(spec.toolName())) {
            arguments.putIfAbsent("initialize_with_readme", true);
        }
        return arguments;
    }

    private void addAliasIfPresent(
            InvocationContext ctx,
            Map<String, Object> arguments,
            String argumentName,
            String stateKey) {
        if (arguments.containsKey(argumentName)) {
            return;
        }
        Object value = ctx.session().state().get(stateKey);
        if (value instanceof String text && text.isBlank()) {
            return;
        }
        if (value != null) {
            arguments.put(argumentName, value);
        }
    }

    private List<String> missingRequiredArguments(Map<String, Object> arguments) {
        return REQUIRED_ARGUMENTS.getOrDefault(spec.toolName(), List.of()).stream()
                .filter(argument -> isMissing(arguments.get(argument)))
                .toList();
    }

    private boolean isMissing(Object value) {
        return value == null || (value instanceof String text && text.isBlank());
    }

    private boolean isVisibilityLiteral(String value) {
        return "private".equals(value) || "internal".equals(value) || "public".equals(value);
    }

    private Event toolSuccessEvent(InvocationContext ctx, ToolExecutor.ToolResult result) {
        Map<String, Object> delta = new LinkedHashMap<>();
        if (spec.outputKey() != null && !spec.outputKey().isBlank()) {
            delta.put(spec.outputKey(), result.output());
        }
        if (result.output() instanceof Map<?, ?> outputMap) {
            spec.outputMapping().forEach((sourceKey, stateKey) ->
                    delta.put(stateKey, outputMap.get(sourceKey)));
        }
        delta.put("nodes", WorkflowStateContract.nodesWithOutput(
                ctx.session().state(),
                nodeId,
                spec.outputKey(),
                result.output(),
                result.durationMillis()));
        return stateEvent(
                ctx,
                "node=" + nodeId + " status=ok durationMs=" + result.durationMillis(),
                delta);
    }
}
