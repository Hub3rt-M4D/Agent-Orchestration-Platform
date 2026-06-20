package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.node.domain.model.TriggerNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@SpringBootTest
class TriggerNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteTriggerNode_happyPath() {
        var workflow = createWorkflow("trigger-workflow");
        var createRequest = nodeRequest(
                NodeType.TRIGGER_NODE,
                workflow.getId(),
                unique("trigger-node"),
                Map.of(
                        "triggerType", TriggerType.WEBHOOK.name(),
                        "configuration", Map.of("endpoint", "/hooks/incoming")));

        TriggerNode created = (TriggerNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        TriggerNode found = reloadNode(created.getId(), TriggerNode.class);
        assertEquals(TriggerType.WEBHOOK, found.getTriggerType());

        var updateRequest = nodeRequest(
                NodeType.TRIGGER_NODE,
                workflow.getId(),
                unique("trigger-node-updated"),
                Map.of(
                        "triggerType", TriggerType.API_REQUEST.name(),
                        "configuration", Map.of("route", "/api/trigger")));

        TriggerNode updated = (TriggerNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals(TriggerType.API_REQUEST, reloadNode(created.getId(), TriggerNode.class).getTriggerType());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createTriggerNode_withInvalidTriggerType_throwsIllegalArgumentException() {
        var workflow = createWorkflow("trigger-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.TRIGGER_NODE,
                workflow.getId(),
                unique("trigger-node-invalid"),
                Map.of(
                        "triggerType", "NOT_A_TRIGGER",
                        "configuration", Map.of()));

        assertThrows(IllegalArgumentException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createTriggerNode_withEmptyConfiguration_persistsAsEdgeCase() {
        var workflow = createWorkflow("trigger-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.TRIGGER_NODE,
                workflow.getId(),
                unique("trigger-node-edge"),
                Map.of(
                        "triggerType", TriggerType.MANUAL.name(),
                        "configuration", Map.of()));

        TriggerNode created = (TriggerNode) nodeService.createNode(edgeRequest);
        TriggerNode reloaded = reloadNode(created.getId(), TriggerNode.class);

        assertEquals(TriggerType.MANUAL, reloaded.getTriggerType());
        assertTrue(reloaded.getConfig().isEmpty());
    }
}
