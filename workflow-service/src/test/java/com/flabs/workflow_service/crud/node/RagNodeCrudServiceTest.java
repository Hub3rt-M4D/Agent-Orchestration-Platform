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
import com.flabs.workflow_service.node.domain.model.RagNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class RagNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteRagNode_happyPath() {
        var workflow = createWorkflow("rag-workflow");
        var createRequest = nodeRequest(
                NodeType.RAG_NODE,
                workflow.getId(),
                unique("rag-node"),
                Map.of(
                        "topK", 5,
                        "similarityThreshold", 80,
                        "reranker", "default-reranker",
                        "chunkOverlap", 20,
                        "scopePermissions", Map.of("workspace", "default")));

        RagNode created = (RagNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        RagNode found = reloadNode(created.getId(), RagNode.class);
        assertEquals(5, found.getTopK());
        assertEquals(80, found.getSimilarityThreshold());

        var updateRequest = nodeRequest(
                NodeType.RAG_NODE,
                workflow.getId(),
                unique("rag-node-updated"),
                Map.of(
                        "topK", 10,
                        "similarityThreshold", 95,
                        "reranker", "hybrid-reranker",
                        "chunkOverlap", 50,
                        "scopePermissions", Map.of("workspace", "restricted")));

        RagNode updated = (RagNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals(10, reloadNode(created.getId(), RagNode.class).getTopK());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createRagNode_withTopKBelowMinimum_throwsConstraintViolationException() {
        var workflow = createWorkflow("rag-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.RAG_NODE,
                workflow.getId(),
                unique("rag-node-invalid"),
                Map.of(
                        "topK", 0,
                        "similarityThreshold", 80,
                        "reranker", "default",
                        "chunkOverlap", 10,
                        "scopePermissions", Map.of()));

        assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createRagNode_withUpperBoundaries_persistsAsEdgeCase() {
        var workflow = createWorkflow("rag-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.RAG_NODE,
                workflow.getId(),
                unique("rag-node-edge"),
                Map.of(
                        "topK", 100,
                        "similarityThreshold", 100,
                        "reranker", "r".repeat(100),
                        "chunkOverlap", 10000,
                        "scopePermissions", Map.of("workspace", "edge")));

        RagNode created = (RagNode) nodeService.createNode(edgeRequest);
        RagNode reloaded = reloadNode(created.getId(), RagNode.class);

        assertEquals(100, reloaded.getTopK());
        assertEquals(10000, reloaded.getChunkOverlap());
        assertEquals("r".repeat(100), reloaded.getReranker());
    }
}
