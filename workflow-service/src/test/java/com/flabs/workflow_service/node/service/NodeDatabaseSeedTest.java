package com.flabs.workflow_service.node.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.AnswerType;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TransformationType;
import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class NodeDatabaseSeedTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private NodeService nodeService;

    @Autowired
    private NodeRepository nodeRepository;

    @Autowired
    private WorkflowRepository workflowRepository;

    @Test
    void createAllNodeTypes_persistsDataAndLeavesItInDatabase() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID modelId = UUID.randomUUID();
        UUID toolId = UUID.randomUUID();

        WorkflowEntity workflow = new WorkflowEntity();
        workflow.setNombre("workflow-seed-" + suffix);
        workflow.setVersion(1);
        workflow = workflowRepository.save(workflow);

        Map<String, Node> createdNodes = new LinkedHashMap<>();

        createdNodes.put("AI_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.AI_NODE,
                "ai-node-seed-" + suffix,
                10,
                10,
                "ai seed " + suffix,
                true,
                60,
                1,
                5,
                workflow.getId(),
                Map.ofEntries(
                        Map.entry("modelId", modelId.toString()),
                        Map.entry("promptTemplate", "Analiza el payload seed " + suffix),
                        Map.entry("temperature", 30),
                        Map.entry("topP", 90),
                        Map.entry("maxTokens", 512),
                        Map.entry("frequencyPenalty", 10),
                        Map.entry("presencePenalty", 5),
                        Map.entry("outputSchema", Map.of("type", "object")),
                        Map.entry("forceStructure", true),
                        Map.entry("useTools", false),
                        Map.entry("useMemory", false)))));

        createdNodes.put("CODE_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.CODE_NODE,
                "code-node-seed-" + suffix,
                100,
                200,
                "code seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "language", CodingLaguageEnum.JAVA.getValue(),
                        "runtime", "java:21",
                        "content", "System.out.println(\"seed " + suffix + "\");",
                        "inputMapping", Map.of("payload", "trigger.payload"),
                        "outputKey", "code.seed",
                        "outputSchema", Map.of("type", "object")))));

        createdNodes.put("DECISION_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.DECISION_NODE,
                "decision-node-seed-" + suffix,
                150,
                220,
                "decision seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "expression", "input.approved == true",
                        "mode", "BOOLEAN"))));

        createdNodes.put("HUMAN_IN_THE_LOOP_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.HUMAN_IN_THE_LOOP_NODE,
                "hitl-node-seed-" + suffix,
                180,
                260,
                "human seed " + suffix,
                true,
                120,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "userPrompt", "Confirma el paso seed " + suffix,
                        "answerType", AnswerType.COMFRIMATION.name(),
                        "answerOptions", Map.of("acceptLabel", "Aceptar", "rejectLabel", "Rechazar"),
                        "timeoutSec", 60,
                        "timeoutAction", "DEFAULT",
                        "defaultAnswer", Map.of("approved", false),
                        "assignedRole", "reviewer",
                        "saveResponse", true))));

        createdNodes.put("RAG_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.RAG_NODE,
                "rag-node-seed-" + suffix,
                210,
                300,
                "rag seed " + suffix,
                true,
                45,
                1,
                10,
                workflow.getId(),
                Map.of(
                        "topK", 5,
                        "similarityThreshold", 80,
                        "reranker", "default-reranker",
                        "chunkOverlap", 20,
                        "scopePermissions", Map.of("workspace", "default")))));

        createdNodes.put("INTERNAL_TOOL_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.INTERNAL_TOOL_NODE,
                "internal-tool-node-seed-" + suffix,
                240,
                340,
                "internal tool seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "application", "GITLAB",
                        "toolName", "create_issue",
                        "inputMapping", Map.of("input", "$.payload"),
                        "outputMapping", Map.of("result", "$.toolResult"),
                        "outputKey", "tool.seed.result"))));

        createdNodes.put("TOOL_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.TOOL_NODE,
                "tool-node-seed-" + suffix,
                250,
                350,
                "tool seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "serverIds", List.of(toolId.toString()),
                        "toolNamesByServer", Map.of(toolId.toString(), List.of("create_issue")),
                        "model", "gemini-2.0-flash",
                        "instructions", "Use tools to complete the task"))));

        createdNodes.put("TRANSFORMATION_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.TRANSFORMATION_NODE,
                "transformation-node-seed-" + suffix,
                270,
                380,
                "transformation seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "transformationType", TransformationType.MAP_FIELDS.name(),
                        "expression", "{ fullName: input.firstName + ' ' + input.lastName }",
                        "inputSchema", Map.of("type", "object"),
                        "outputSchema", Map.of("type", "object")))));

        createdNodes.put("TRIGGER_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.TRIGGER_NODE,
                "trigger-node-seed-" + suffix,
                300,
                420,
                "trigger seed " + suffix,
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "triggerType", TriggerType.MANUAL.name(),
                        "configuration", Map.of("source", "seed-test")))));

        createdNodes.put("PARALLEL_EXECUTION_NODE", createAndVerifyNode(workflow.getId(), new CreateNodeRequest(
                NodeType.PARALLEL_EXECUTION_NODE,
                "parallel-execution-node-seed-" + suffix,
                330,
                460,
                "parallel execution seed " + suffix,
                true,
                90,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "executionNodes", List.of(
                                createdNodes.get("AI_NODE").getId().toString(),
                                createdNodes.get("CODE_NODE").getId().toString(),
                                createdNodes.get("INTERNAL_TOOL_NODE").getId().toString())))));

        System.out.println("Seed workflow created with id: " + workflow.getId());
        System.out.println("Seed suffix: " + suffix);
        createdNodes.forEach((type, node) -> System.out.println(type + " created with id: " + node.getId()));
    }

    private Node createAndVerifyNode(UUID workflowId, CreateNodeRequest request) {
        Node created = nodeService.createNode(request);

        NodeEntity persisted = nodeRepository.findById(created.getId())
                .orElseThrow(() -> new AssertionError("Node was not persisted"));

        Node loaded = nodeService.findById(created.getId());

        assertNotNull(created.getId());
        assertEquals(workflowId, persisted.getWorkflow().getId());
        assertEquals(request.getType(), persisted.getType());
        assertEquals(request.getType(), loaded.getType());

        return created;
    }
}
