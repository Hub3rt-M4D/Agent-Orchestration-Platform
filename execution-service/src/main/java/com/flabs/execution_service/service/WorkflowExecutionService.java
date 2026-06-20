package com.flabs.execution_service.service;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.flabs.execution_service.exceptions.AiFirewallExecutionException;
import com.flabs.execution_service.exceptions.ProviderApiExecutionException;
import com.flabs.execution_service.firewall.AiFirewallGuardService;
import com.flabs.execution_service.history.WorkflowExecutionEntity;
import com.flabs.execution_service.history.WorkflowExecutionHistoryService;
import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionEnvelope;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionStep;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.observability.WorkflowTelemetryRecorder;
import com.flabs.execution_service.proxy.CompileServiceProxy;
import com.flabs.execution_service.runner.AgentRunner;
import com.flabs.execution_service.runner.AgentRunner.RunResult;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;
import com.google.adk.agents.BaseAgent;
import com.google.genai.errors.ApiException;


@Service
public class WorkflowExecutionService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowExecutionService.class);

    private final CompileServiceProxy compileServiceProxy;
    private final CompiledNodeAgentFactory nodeAgentFactory;
    private final ExecutionRequestNormalizer requestNormalizer;
    private final WorkflowInitialStateFactory initialStateFactory;
    private final WorkflowExecutionHistoryService historyService;
    private final AiFirewallGuardService aiFirewallGuardService;
    private final WorkflowTelemetryRecorder telemetryRecorder;

    public WorkflowExecutionService(
            CompileServiceProxy compileServiceProxy,
            CompiledNodeAgentFactory nodeAgentFactory,
            ExecutionRequestNormalizer requestNormalizer,
            WorkflowInitialStateFactory initialStateFactory,
            WorkflowExecutionHistoryService historyService,
            AiFirewallGuardService aiFirewallGuardService,
            WorkflowTelemetryRecorder telemetryRecorder) {
        this.compileServiceProxy = compileServiceProxy;
        this.nodeAgentFactory = nodeAgentFactory;
        this.requestNormalizer = requestNormalizer;
        this.initialStateFactory = initialStateFactory;
        this.historyService = historyService;
        this.aiFirewallGuardService = aiFirewallGuardService;
        this.telemetryRecorder = telemetryRecorder;
    }

    public WorkflowExecutionResult execute(UUID workflowId, WorkflowExecutionRequest request) {
        ExecutionRequestContext context = requestNormalizer.normalize(request);
        putMdc("workflowId", workflowId);
        putMdc("userId", context.userId());
        putMdc("sessionId", context.sessionId());
        try {
            log.info("Iniciando ejecucion de workflow workflowId={} userId={} sessionId={}",
                    workflowId, context.userId(), context.sessionId());
            long start = System.currentTimeMillis();

            CompiledWorkflow compiledWorkflow = compileServiceProxy.compileWorkflow(workflowId);
            log.debug("Workflow compilado version={} pasos={} entryNodeId={}",
                    compiledWorkflow.workflowVersion(), compiledWorkflow.executionOrder().size(), compiledWorkflow.entryNodeId());
            WorkflowExecutionEntity execution = historyService.start(workflowId, context, compiledWorkflow);
            putMdc("executionId", execution.getId());
            String executionId = execution.getId() == null ? "" : execution.getId().toString();
            telemetryRecorder.tagCurrentSpan(
                    executionId,
                    workflowId.toString(),
                    String.valueOf(compiledWorkflow.workflowVersion()),
                    context.userId(),
                    context.sessionId());
            log.info("Historial de ejecucion creado executionId={} workflowId={}", execution.getId(), workflowId);

            List<SecurityEvent> securityEvents = new ArrayList<>();
            List<NodeExecutionStep> recordedSteps = List.of();
            List<NodeExecutionEnvelope> recordedEnvelopes = List.of();
            try {
                recordSecurityEvent(securityEvents, aiFirewallGuardService.validateWorkflowPreflight(compiledWorkflow, context));

                BaseAgent workflowAgent = nodeAgentFactory.createWorkflowAgent(compiledWorkflow);
                log.debug("Agente ADK creado agentName='{}' nodos={}",
                        workflowAgent.name(), compiledWorkflow.nodes().size());

                Map<String, Object> state = initialStateFactory.create(context);
                state.put("__workflow.id", workflowId.toString());

                RunResult runResult = AgentRunner.runDetailed(
                        workflowAgent,
                        context.userMessage(),
                        context.userId(),
                        context.sessionId(),
                        state);
                String finalOutput = runResult.finalOutput();
                recordedSteps = runResult.steps().stream()
                        .map(step -> new NodeExecutionStep(
                                step.index(),
                                step.author(),
                                displayNodeName(compiledWorkflow, step.author()),
                                step.input(),
                                step.output(),
                                step.finalResponse()))
                        .toList();
                recordedEnvelopes = runResult.envelopes().stream()
                        .map(envelope -> {
                            CompiledNode node = nodeForAuthor(compiledWorkflow, envelope.nodeName());
                            return new NodeExecutionEnvelope(
                                    node == null ? envelope.nodeId() : node.id().toString(),
                                    node == null ? envelope.nodeName() : node.name(),
                                    envelope.outputKey(),
                                    envelope.output(),
                                    envelope.statePatch(),
                                    envelope.status());
                        })
                        .toList();
                recordSecurityEvent(securityEvents, aiFirewallGuardService.validateOutput(workflowId, compiledWorkflow, context, finalOutput));

                long durationMs = System.currentTimeMillis() - start;
                if (finalOutput == null || finalOutput.isBlank()) {
                    log.warn("Workflow finalizo sin respuesta de texto executionId={} workflowId={} durationMs={}",
                            execution.getId(), workflowId, durationMs);
                } else {
                    log.info("Ejecucion de workflow completada executionId={} workflowId={} outputChars={} durationMs={}",
                            execution.getId(), workflowId, finalOutput.length(), durationMs);
                }

                WorkflowExecutionResult result = new WorkflowExecutionResult(
                        workflowId,
                        recordedSteps,
                        recordedEnvelopes,
                        finalOutput,
                        securityEvents);
                WorkflowExecutionResult savedResult = historyService.finishSuccess(execution, result, durationMs);
                telemetryRecorder.recordWorkflowSuccess(compiledWorkflow, savedResult, durationMs);
                return savedResult;
            } catch (AiFirewallExecutionException e) {
                recordSecurityEvent(securityEvents, securityEvent(e));
                long durationMs = System.currentTimeMillis() - start;
                telemetryRecorder.recordWorkflowFailure(
                        compiledWorkflow,
                        durationMs,
                        e,
                        recordedSteps,
                        recordedEnvelopes,
                        securityEvents);
                historyService.finishFailure(
                        execution,
                        e,
                        durationMs,
                        recordedSteps,
                        recordedEnvelopes,
                        securityEvents);
                throw e;
            } catch (RuntimeException e) {
                recordSecurityEvent(securityEvents, securityEvent(e));
                RuntimeException responseError = providerApiException(e);
                long durationMs = System.currentTimeMillis() - start;
                telemetryRecorder.recordWorkflowFailure(
                        compiledWorkflow,
                        durationMs,
                        e,
                        recordedSteps,
                        recordedEnvelopes,
                        securityEvents);
                historyService.finishFailure(
                        execution,
                        e,
                        durationMs,
                        recordedSteps,
                        recordedEnvelopes,
                        securityEvents);
                throw responseError == null ? e : responseError;
            }
        } finally {
            clearWorkflowMdc();
        }
    }

    private void putMdc(String key, Object value) {
        if (value != null && !String.valueOf(value).isBlank()) {
            MDC.put(key, String.valueOf(value));
        }
    }

    private void clearWorkflowMdc() {
        MDC.remove("executionId");
        MDC.remove("workflowId");
        MDC.remove("userId");
        MDC.remove("sessionId");
    }

    private RuntimeException providerApiException(RuntimeException error) {
        ApiException apiException = findCause(error, ApiException.class);
        if (apiException == null) {
            return null;
        }
        HttpStatus status = HttpStatus.resolve(apiException.code());
        if (status == null || !status.isError()) {
            status = HttpStatus.BAD_GATEWAY;
        }
        String errorCode = apiException.code() == HttpStatus.TOO_MANY_REQUESTS.value()
                ? "GENAI_QUOTA_EXCEEDED"
                : "GENAI_API_ERROR";
        return new ProviderApiExecutionException(
                "gemini",
                status,
                errorCode,
                apiException.message(),
                error);
    }

    private <T extends Throwable> T findCause(Throwable error, Class<T> type) {
        Throwable current = error;
        while (current != null) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }

    private void recordSecurityEvent(List<SecurityEvent> securityEvents, SecurityEvent event) {
        if (event != null) {
            securityEvents.add(event);
        }
    }

    private SecurityEvent securityEvent(RuntimeException error) {
        if (error instanceof AiFirewallExecutionException firewallException) {
            return firewallException.getSecurityEvent();
        }
        return null;
    }

    private String displayNodeName(CompiledWorkflow workflow, String author) {
        CompiledNode node = nodeForAuthor(workflow, author);
        return node == null ? author : node.name();
    }

    private CompiledNode nodeForAuthor(CompiledWorkflow workflow, String author) {
        if (author == null || author.isBlank()) {
            return null;
        }
        return workflow.nodes().stream()
                .filter(node -> author.endsWith(node.id().toString()))
                .findFirst()
                .orElse(null);
    }

}
