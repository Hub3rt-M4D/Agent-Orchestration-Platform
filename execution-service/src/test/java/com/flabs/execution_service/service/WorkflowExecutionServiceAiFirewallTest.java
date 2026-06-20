package com.flabs.execution_service.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.flabs.execution_service.exceptions.AiFirewallExecutionException;
import com.flabs.execution_service.firewall.AiFirewallGuardService;
import com.flabs.execution_service.firewall.FirewallDecision;
import com.flabs.execution_service.history.WorkflowExecutionEntity;
import com.flabs.execution_service.history.WorkflowExecutionHistoryService;
import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.observability.WorkflowTelemetryRecorder;
import com.flabs.execution_service.proxy.CompileServiceProxy;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowExecutionServiceAiFirewallTest {

    @Test
    @SuppressWarnings("unchecked")
    void execute_humanRequiredFirewallDecisionFailsWithoutCreatingHumanTask() {
        UUID workflowId = UUID.randomUUID();
        ExecutionRequestContext context = new ExecutionRequestContext(
                "run it",
                "user-1",
                "session-1",
                "Risky workflow",
                Map.of("input", "hello"));
        SecurityEvent event = humanRequiredEvent();
        AiFirewallExecutionException exception = new AiFirewallExecutionException("requires human", event);

        CompileServiceProxy compileServiceProxy = mock(CompileServiceProxy.class);
        CompiledNodeAgentFactory nodeAgentFactory = mock(CompiledNodeAgentFactory.class);
        ExecutionRequestNormalizer requestNormalizer = mock(ExecutionRequestNormalizer.class);
        WorkflowInitialStateFactory initialStateFactory = mock(WorkflowInitialStateFactory.class);
        WorkflowExecutionHistoryService historyService = mock(WorkflowExecutionHistoryService.class);
        AiFirewallGuardService firewallGuardService = mock(AiFirewallGuardService.class);
        WorkflowTelemetryRecorder telemetryRecorder = mock(WorkflowTelemetryRecorder.class);

        when(requestNormalizer.normalize(any())).thenReturn(context);
        when(compileServiceProxy.compileWorkflow(workflowId)).thenReturn(compiledWorkflow(workflowId));
        WorkflowExecutionEntity entity = new WorkflowExecutionEntity();
        entity.setWorkflowId(workflowId);
        when(historyService.start(any(), any(), any())).thenReturn(entity);
        when(firewallGuardService.validateWorkflowPreflight(any(), any())).thenThrow(exception);

        WorkflowExecutionService service = new WorkflowExecutionService(
                compileServiceProxy,
                nodeAgentFactory,
                requestNormalizer,
                initialStateFactory,
                historyService,
                firewallGuardService,
                telemetryRecorder);

        assertThatThrownBy(() -> service.execute(workflowId, new WorkflowExecutionRequest()))
                .isSameAs(exception);

        verify(nodeAgentFactory, never()).createWorkflowAgent(any());
        ArgumentCaptor<List<SecurityEvent>> eventsCaptor = ArgumentCaptor.forClass(List.class);
        verify(historyService).finishFailure(
                eq(entity),
                eq(exception),
                anyLong(),
                anyList(),
                anyList(),
                eventsCaptor.capture());
        assertThat(eventsCaptor.getValue()).containsExactly(event);
    }

    private CompiledWorkflow compiledWorkflow(UUID workflowId) {
        return new CompiledWorkflow(
                UUID.randomUUID(),
                workflowId,
                1,
                "compile-service.v1",
                "compiled-workflow.v1",
                "hash",
                null,
                Map.of(),
                List.of(),
                List.of(),
                List.of());
    }

    private SecurityEvent humanRequiredEvent() {
        return new SecurityEvent(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                "EXECUTION_START",
                "iniciar ejecucion de workflow",
                "blocked",
                FirewallDecision.HUMAN_REQUIRED.name(),
                "HIGH",
                88,
                null,
                null,
                List.of("La herramienta de agente parece ejecutar una accion destructiva o con efectos externos."),
                List.of("AGENT_TOOL_MUTATION_REQUIRES_HUMAN"),
                List.of("Solicitar aprobacion humana"),
                List.of(),
                Map.of(),
                7,
                "2026-05-22T05:20:00Z");
    }
}
