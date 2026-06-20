package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.model.AiNode;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class AiNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteAiNode_happyPath() {
        var workflow = createWorkflow("ai-workflow");
        var createRequest = nodeRequest(
                NodeType.AI_NODE,
                workflow.getId(),
                unique("ai-node"),
                Map.ofEntries(
                        Map.entry("modelId", UUID.randomUUID().toString()),
                        Map.entry("promptTemplate", "Summarize the payload"),
                        Map.entry("temperature", 25),
                        Map.entry("topP", 90),
                        Map.entry("maxTokens", 256),
                        Map.entry("frequencyPenalty", 10),
                        Map.entry("presencePenalty", 5),
                        Map.entry("outputSchema", Map.of("type", "object")),
                        Map.entry("forceStructure", true),
                        Map.entry("useTools", false),
                        Map.entry("useMemory", true),
                        Map.entry("outputKey", "ai.triage")));

        AiNode created = (AiNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        AiNode found = reloadNode(created.getId(), AiNode.class);
        assertEquals("Summarize the payload", found.getPromptTemplate());
        assertEquals(256, found.getMaxTokens());
        assertEquals("ai.triage", found.getOutputKey());

        var updateRequest = nodeRequest(
                NodeType.AI_NODE,
                workflow.getId(),
                unique("ai-node-updated"),
                Map.ofEntries(
                        Map.entry("modelId", UUID.randomUUID()),
                        Map.entry("promptTemplate", "Extract structured fields"),
                        Map.entry("temperature", 10),
                        Map.entry("topP", 80),
                        Map.entry("maxTokens", 128),
                        Map.entry("frequencyPenalty", 0),
                        Map.entry("presencePenalty", 0),
                        Map.entry("outputSchema", Map.of("type", "object", "title", "Response")),
                        Map.entry("forceStructure", false),
                        Map.entry("useTools", true),
                        Map.entry("useMemory", false),
                        Map.entry("outputKey", "ai.updated")));

        AiNode updated = (AiNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals("Extract structured fields", reloadNode(created.getId(), AiNode.class).getPromptTemplate());
        assertEquals("ai.updated", reloadNode(created.getId(), AiNode.class).getOutputKey());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createAiNode_withZeroMaxTokens_throwsConstraintViolationException() {
        var workflow = createWorkflow("ai-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.AI_NODE,
                workflow.getId(),
                unique("ai-node-invalid"),
                Map.of(
                        "modelId", UUID.randomUUID(),
                        "promptTemplate", "invalid",
                        "temperature", 20,
                        "topP", 80,
                        "maxTokens", 0,
                        "frequencyPenalty", 0,
                        "presencePenalty", 0,
                        "forceStructure", false,
                        "useTools", false,
                        "useMemory", false));

        assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createAiNode_withMinimumBoundaries_persistsAsEdgeCase() {
        var workflow = createWorkflow("ai-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.AI_NODE,
                workflow.getId(),
                unique("ai-node-edge"),
                Map.of(
                        "modelId", UUID.randomUUID(),
                        "temperature", 0,
                        "topP", 0,
                        "maxTokens", 1,
                        "frequencyPenalty", 0,
                        "presencePenalty", 0,
                        "forceStructure", false,
                        "useTools", false,
                        "useMemory", false));

        AiNode created = (AiNode) nodeService.createNode(edgeRequest);
        AiNode reloaded = reloadNode(created.getId(), AiNode.class);

        assertEquals(0, reloaded.getTemperature());
        assertEquals(1, reloaded.getMaxTokens());
        assertNull(reloaded.getPromptTemplate());
        assertNull(reloaded.getOutputSchema());
    }
}
