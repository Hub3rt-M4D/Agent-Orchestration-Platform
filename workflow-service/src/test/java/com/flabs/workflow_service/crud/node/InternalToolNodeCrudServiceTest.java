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
import com.flabs.workflow_service.node.domain.model.InternalToolNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@SpringBootTest
class InternalToolNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteInternalToolNode_happyPath() {
        var workflow = createWorkflow("internal-tool-workflow");
        var createRequest = nodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                workflow.getId(),
                unique("internal-tool-node"),
                Map.of(
                        "application", "GITLAB",
                        "toolName", "create_issue",
                        "inputMapping", Map.of("payload", "$.input"),
                        "outputMapping", Map.of("result", "$.toolOutput"),
                        "outputKey", "tool.createIssue"));

        InternalToolNode created = (InternalToolNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertEquals("create_issue", created.getToolName());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));

        InternalToolNode found = reloadNode(created.getId(), InternalToolNode.class);
        assertEquals("$.input", found.getInputMapping().get("payload"));
        assertEquals("tool.createIssue", found.getOutputKey());

        var updateRequest = nodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                workflow.getId(),
                unique("internal-tool-node-updated"),
                Map.of(
                        "application", "GITLAB",
                        "toolName", "create_branch",
                        "inputMapping", Map.of("payload", "$.updated"),
                        "outputMapping", Map.of("result", "$.updatedOutput"),
                        "outputKey", "tool.createBranch"));

        InternalToolNode updated = (InternalToolNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals("$.updated", reloadNode(created.getId(), InternalToolNode.class).getInputMapping().get("payload"));
        assertEquals("tool.createBranch", reloadNode(created.getId(), InternalToolNode.class).getOutputKey());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createInternalToolNode_withApplication_persistsSuccessfully() {
        var workflow = createWorkflow("internal-tool-application-workflow");
        var request = nodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                workflow.getId(),
                unique("internal-tool-application"),
                Map.of(
                        "application", "MICROSOFT_GRAPH",
                        "toolName", "list_emails",
                        "inputMapping", Map.of("top", "$.limit"),
                        "outputMapping", Map.of()));

        InternalToolNode created = (InternalToolNode) nodeService.createNode(request);

        assertEquals("MICROSOFT_GRAPH", reloadNode(created.getId(), InternalToolNode.class).getApplication());
        assertEquals("tool.output", reloadNode(created.getId(), InternalToolNode.class).getOutputKey());
    }

    @Test
    void createInternalToolNode_withInvalidApplication_throwsIllegalArgumentException() {
        var workflow = createWorkflow("internal-tool-invalid-application-workflow");
        var invalidRequest = nodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                workflow.getId(),
                unique("internal-tool-invalid"),
                Map.of(
                        "application", "NOT_A_TOOL_APP",
                        "toolName", "create_issue",
                        "inputMapping", Map.of(),
                        "outputMapping", Map.of()));

        assertThrows(IllegalArgumentException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createInternalToolNode_withEmptyMappings_persistsAsEdgeCase() {
        var workflow = createWorkflow("internal-tool-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                workflow.getId(),
                unique("internal-tool-edge"),
                Map.of(
                        "application", "GITLAB",
                        "toolName", "create_repository",
                        "inputMapping", Map.of(),
                        "outputMapping", Map.of()));

        InternalToolNode created = (InternalToolNode) nodeService.createNode(edgeRequest);
        InternalToolNode reloaded = reloadNode(created.getId(), InternalToolNode.class);

        assertTrue(reloaded.getInputMapping().isEmpty());
        assertTrue(reloaded.getOutputMapping().isEmpty());
    }
}
