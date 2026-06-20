package com.flabs.workflow_service.firewall;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.web.CreateWorkflowRequest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiFirewallGuardServiceTest {

    @Test
    void validateNodeSave_humanRequired_doesNotBlockDesignTimeSave() {
        AiFirewallClient client = mock(AiFirewallClient.class);
        when(client.analyzeNode(any())).thenReturn(response(FirewallDecision.HUMAN_REQUIRED));
        AiFirewallGuardService guard = new AiFirewallGuardService(client, true, true);

        assertDoesNotThrow(() -> guard.validateNodeSave(toolNodeRequest()));
    }

    @Test
    void validateWorkflowSave_blockDecision_doesNotBlockDesignTimeSave() {
        AiFirewallClient client = mock(AiFirewallClient.class);
        when(client.analyzeWorkflow(any())).thenReturn(response(FirewallDecision.BLOCK));
        AiFirewallGuardService guard = new AiFirewallGuardService(client, true, true);

        assertDoesNotThrow(() -> guard.validateWorkflowSave(workflowRequest()));
    }

    @Test
    void validateNodeSave_firewallUnavailable_doesNotBlockDesignTimeSave() {
        AiFirewallClient client = mock(AiFirewallClient.class);
        when(client.analyzeNode(any())).thenThrow(new RuntimeException("unavailable"));
        AiFirewallGuardService guard = new AiFirewallGuardService(client, true, true);

        assertDoesNotThrow(() -> guard.validateNodeSave(toolNodeRequest()));
    }

    private CreateNodeRequest toolNodeRequest() {
        return new CreateNodeRequest(
                NodeType.TOOL_NODE,
                "GitLab write tool",
                10,
                20,
                "Tool node with external mutation",
                true,
                30,
                3,
                5,
                UUID.randomUUID(),
                Map.of(
                        "toolName", "push_files",
                        "toolNamesByServer", Map.of("mcp-server", List.of("push_files"))));
    }

    private CreateWorkflowRequest workflowRequest() {
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setProyectoId(UUID.randomUUID());
        request.setAgenteId(UUID.randomUUID());
        request.setCreadoPor(UUID.randomUUID());
        request.setNombre("Workflow risky draft");
        request.setDescripcion("Draft with risky tools");
        request.setVersion(1);
        request.setAdjacencyMatrix(Map.of());
        return request;
    }

    private FirewallAnalysisResponse response(FirewallDecision decision) {
        return new FirewallAnalysisResponse(
                UUID.randomUUID().toString(),
                FirewallStage.NODE_SAVE,
                decision,
                "HIGH",
                88,
                List.of("risk"),
                List.of("RULE"),
                List.of(),
                Map.of(),
                List.of("review"));
    }
}
