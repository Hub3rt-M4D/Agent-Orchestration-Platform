package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.ToolNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@SpringBootTest
class ToolNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteToolNode_happyPath() {
        var workflow = createWorkflow("tool-workflow");
        var createRequest = nodeRequest(
                NodeType.TOOL_NODE,
                workflow.getId(),
                unique("tool-node"),
                Map.of(
                        "serverIds", List.of(UUID.randomUUID().toString(), UUID.randomUUID().toString()),
                        "model", "gemini-2.0-flash",
                        "instructions", "Use GitLab tools to complete the task"));

        ToolNode created = (ToolNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertEquals(2, created.getServerIds().size());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        ToolNode found = reloadNode(created.getId(), ToolNode.class);
        assertEquals("gemini-2.0-flash", found.getModel());
        assertEquals("Use GitLab tools to complete the task", found.getInstructions());

        UUID newServerId = UUID.randomUUID();
        var updateRequest = nodeRequest(
                NodeType.TOOL_NODE,
                workflow.getId(),
                unique("tool-node-updated"),
                Map.of(
                        "serverIds", List.of(newServerId.toString()),
                        "model", "gemini-1.5-pro",
                        "instructions", "Updated instructions",
                        "outputKey", "tool.result"));

        ToolNode updated = (ToolNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        ToolNode reloaded = reloadNode(created.getId(), ToolNode.class);
        assertEquals(1, reloaded.getServerIds().size());
        assertEquals(newServerId, reloaded.getServerIds().get(0));
        assertEquals("gemini-1.5-pro", reloaded.getModel());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createToolNode_withEmptyServerIds_persistsAsEdgeCase() {
        var workflow = createWorkflow("tool-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.TOOL_NODE,
                workflow.getId(),
                unique("tool-node-edge"),
                Map.of(
                        "serverIds", List.of(),
                        "instructions", "No servers yet"));

        ToolNode created = (ToolNode) nodeService.createNode(edgeRequest);
        ToolNode reloaded = reloadNode(created.getId(), ToolNode.class);

        assertTrue(reloaded.getServerIds().isEmpty());
    }

    @Test
    void createToolNode_withoutOptionalFields_persistsSuccessfully() {
        var workflow = createWorkflow("tool-minimal-workflow");
        var request = nodeRequest(
                NodeType.TOOL_NODE,
                workflow.getId(),
                unique("tool-node-minimal"),
                Map.of("serverIds", List.of(UUID.randomUUID().toString())));

        ToolNode created = (ToolNode) nodeService.createNode(request);

        assertNotNull(created.getId());
        assertNotNull(reloadNode(created.getId(), ToolNode.class));
    }
}
