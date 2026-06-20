package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.CodeNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@SpringBootTest
class CodeNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteCodeNode_happyPath() {
        var workflow = createWorkflow("code-workflow");
        UUID sandboxPolicyId = UUID.randomUUID();
        var createRequest = nodeRequest(
                NodeType.CODE_NODE,
                workflow.getId(),
                unique("code-node"),
                Map.of(
                        "language", CodingLaguageEnum.JAVA.getValue(),
                        "runtime", "java:21",
                        "content", "System.out.println(\"hello\");",
                        "inputMapping", Map.of("payload", "trigger.payload"),
                        "outputKey", "code.result",
                        "outputSchema", Map.of("type", "object"),
                        "sandboxPolicyId", sandboxPolicyId.toString()));

        CodeNode created = (CodeNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        CodeNode found = reloadNode(created.getId(), CodeNode.class);
        assertEquals(CodingLaguageEnum.JAVA, found.getLanguage());
        assertEquals("java:21", found.getRuntime());
        assertEquals("System.out.println(\"hello\");", found.getContent());
        assertEquals(Map.of("payload", "trigger.payload"), found.getInputMapping());
        assertEquals("code.result", found.getOutputKey());
        assertEquals(Map.of("type", "object"), found.getOutputSchema());
        assertEquals(sandboxPolicyId, found.getSandboxPolicyId());

        var updateRequest = nodeRequest(
                NodeType.CODE_NODE,
                workflow.getId(),
                unique("code-node-updated"),
                Map.of(
                        "language", CodingLaguageEnum.PYTHON.getValue(),
                        "runtime", "python:3.12",
                        "content", "print(\"updated\")",
                        "inputMapping", Map.of("payload", "normalized.payload"),
                        "outputKey", "code.updated",
                        "outputSchema", Map.of("type", "string")));

        CodeNode updated = (CodeNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        CodeNode reloadedUpdated = reloadNode(created.getId(), CodeNode.class);
        assertEquals(CodingLaguageEnum.PYTHON, reloadedUpdated.getLanguage());
        assertEquals("python:3.12", reloadedUpdated.getRuntime());
        assertEquals("code.updated", reloadedUpdated.getOutputKey());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createCodeNode_withUnsupportedLanguage_throwsIllegalArgumentException() {
        var workflow = createWorkflow("code-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.CODE_NODE,
                workflow.getId(),
                unique("code-node-invalid"),
                Map.of("language", "ruby", "content", "puts 1", "outputKey", "code.result"));

        assertThrows(IllegalArgumentException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createCodeNode_withMinimumContentLength_persistsAsEdgeCase() {
        var workflow = createWorkflow("code-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.CODE_NODE,
                workflow.getId(),
                unique("code-node-edge"),
                Map.of(
                        "language", CodingLaguageEnum.PYTHON.getValue(),
                        "content", "x",
                        "inputMapping", Map.of(),
                        "outputKey", "code.edge"));

        CodeNode created = (CodeNode) nodeService.createNode(edgeRequest);
        CodeNode reloaded = reloadNode(created.getId(), CodeNode.class);

        assertEquals(CodingLaguageEnum.PYTHON, reloaded.getLanguage());
        assertEquals("python:3.12", reloaded.getRuntime());
        assertEquals("x", reloaded.getContent());
        assertEquals(Map.of(), reloaded.getInputMapping());
        assertEquals("code.edge", reloaded.getOutputKey());
    }
}
