package com.flabs.workflow_service.node.service;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.flabs.workflow_service.firewall.AiFirewallGuardService;
import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.creator.NodeCreator;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.CodeNode;
import com.flabs.workflow_service.node.exceptions.InvalidNodeTypeException;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.handler.NodePersistenceHandler;
import com.flabs.workflow_service.node.persistence.mapper.NodeEntityMapper;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

@DisplayName("NodeService")
class NodeServiceTest {

    // -----------------------------------------------------------------------
    // Infrastructure stubs
    // -----------------------------------------------------------------------

    private final RecordingNodeRepository nodeRepository = new RecordingNodeRepository();
    private final RecordingWorkflowRepository workflowRepository = new RecordingWorkflowRepository();
    private final RecordingHandler handler = new RecordingHandler();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final NodeEntityMapper mapper = new NodeEntityMapper();

    private NodeService nodeService;

    @BeforeEach
    void setUp() {
        nodeRepository.reset();
        handler.reset();
        nodeService = new NodeService(
                nodeRepository.repository(),
                mapper,
                List.of(new CodeNodeCreatorStub()),
                List.of(handler),
                validator,
                workflowRepository.repository(),
                org.mockito.Mockito.mock(AiFirewallGuardService.class));
    }

    // -----------------------------------------------------------------------
    // Helper: valid CreateNodeRequest for CODE_NODE
    // -----------------------------------------------------------------------

    private CreateNodeRequest validCodeRequest(UUID workflowId) {
        return new CreateNodeRequest(
                NodeType.CODE_NODE,
                "My Code Node",
                10, 20,
                "description",
                true,
                30, 0, 0,
                workflowId,
                Map.of("language", CodingLaguageEnum.JAVA.getValue(), "content", "System.out.println(\"ok\");"));
    }

    // -----------------------------------------------------------------------
    // createNode
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-001 to TC-NS-006: createNode")
    class CreateNode {

        @Test
        @DisplayName("TC-NS-001: createNode – valid request with workflow assigns workflow and returns node with generated id")
        void createNode_validRequestWithWorkflow_returnsNodeWithGeneratedId() {
            UUID workflowId = UUID.randomUUID();
            WorkflowEntity workflow = workflowWithId(workflowId);
            workflowRepository.add(workflow);
            UUID generatedId = UUID.randomUUID();
            nodeRepository.generatedId = generatedId;

            Node created = nodeService.createNode(validCodeRequest(workflowId));

            assertNotNull(created);
            assertEquals(generatedId, created.getId());
            assertSame(workflow, nodeRepository.savedEntity.getWorkflow());
            assertSame(nodeRepository.savedEntity, handler.savedEntity);
        }

        @Test
        @DisplayName("TC-NS-002: createNode – null workflowId saves node without workflow association")
        void createNode_nullWorkflowId_savesNodeWithoutWorkflow() {
            nodeRepository.generatedId = UUID.randomUUID();

            Node created = nodeService.createNode(validCodeRequest(null));

            assertNotNull(created);
            assertNull(nodeRepository.savedEntity.getWorkflow());
        }

        @Test
        @DisplayName("TC-NS-003: createNode – unknown node type throws InvalidNodeTypeException")
        void createNode_unknownNodeType_throwsInvalidNodeTypeException() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.AI_NODE, "Node", 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(InvalidNodeTypeException.class, () -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-004: createNode – workflowId not found throws WorkflowNotFoundException")
        void createNode_workflowIdNotFound_throwsWorkflowNotFoundException() {
            nodeRepository.generatedId = UUID.randomUUID();
            UUID unknownWorkflowId = UUID.randomUUID();

            assertThrows(WorkflowNotFoundException.class,
                    () -> nodeService.createNode(validCodeRequest(unknownWorkflowId)));
        }

        @Test
        @DisplayName("TC-NS-005: createNode – blank name triggers ConstraintViolationException")
        void createNode_blankName_throwsConstraintViolationException() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "  ", 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-006: createNode – name exceeding 100 chars triggers ConstraintViolationException")
        void createNode_nameTooLong_throwsConstraintViolationException() {
            String longName = "A".repeat(101);
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, longName, 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(request));
        }
    }

    // -----------------------------------------------------------------------
    // findById
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-010 to TC-NS-011: findById")
    class FindById {

        @Test
        @DisplayName("TC-NS-010: findById – existing id delegates to handler and returns domain node")
        void findById_existingId_returnsDomainNode() {
            UUID id = UUID.randomUUID();
            NodeEntity entity = nodeEntityWithType(id, NodeType.CODE_NODE);
            nodeRepository.findByIdResult = entity;
            Node expected = codeNode();
            handler.loadResult = expected;

            Node found = nodeService.findById(id);

            assertSame(expected, found);
            assertSame(entity, handler.loadedEntity);
        }

        @Test
        @DisplayName("TC-NS-011: findById – non-existent id throws NodeNotFoundException")
        void findById_nonExistentId_throwsNodeNotFoundException() {
            assertThrows(NodeNotFoundException.class, () -> nodeService.findById(UUID.randomUUID()));
        }
    }

    // -----------------------------------------------------------------------
    // findAll
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-020 to TC-NS-021: findAll")
    class FindAll {

        @Test
        @DisplayName("TC-NS-020: findAll – empty repository returns empty list")
        void findAll_emptyRepository_returnsEmptyList() {
            nodeRepository.allEntities = List.of();

            List<Node> result = nodeService.findAll();

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("TC-NS-021: findAll – two stored nodes returns list with both mapped through handler")
        void findAll_twoNodes_returnsBothMappedNodes() {
            Node n1 = codeNode();
            Node n2 = codeNode();
            NodeEntity e1 = nodeEntityWithType(UUID.randomUUID(), NodeType.CODE_NODE);
            NodeEntity e2 = nodeEntityWithType(UUID.randomUUID(), NodeType.CODE_NODE);
            nodeRepository.allEntities = List.of(e1, e2);
            handler.loadResults = new ArrayList<>(List.of(n1, n2));

            List<Node> result = nodeService.findAll();

            assertEquals(2, result.size());
        }
    }

    // -----------------------------------------------------------------------
    // updateNode
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-030 to TC-NS-034: updateNode")
    class UpdateNode {

        @Test
        @DisplayName("TC-NS-030: updateNode – existing node updates entity fields and returns node with same id")
        void updateNode_existingNode_returnsUpdatedNodeWithSameId() {
            UUID nodeId = UUID.randomUUID();
            NodeEntity existingEntity = nodeEntityWithType(nodeId, NodeType.CODE_NODE);
            nodeRepository.findByIdResult = existingEntity;

            Node updated = nodeService.updateNode(nodeId, validCodeRequest(null));

            assertEquals(nodeId, updated.getId());
            assertSame(existingEntity, handler.updatedEntity);
        }

        @Test
        @DisplayName("TC-NS-031: updateNode – non-existent id throws NodeNotFoundException")
        void updateNode_nonExistentId_throwsNodeNotFoundException() {
            assertThrows(NodeNotFoundException.class,
                    () -> nodeService.updateNode(UUID.randomUUID(), validCodeRequest(null)));
        }

        @Test
        @DisplayName("TC-NS-032: updateNode – workflow id changes to new workflow")
        void updateNode_withNewWorkflowId_reassignsWorkflow() {
            UUID nodeId = UUID.randomUUID();
            UUID newWorkflowId = UUID.randomUUID();

            WorkflowEntity oldWorkflow = workflowWithId(UUID.randomUUID());
            WorkflowEntity newWorkflow = workflowWithId(newWorkflowId);
            workflowRepository.add(newWorkflow);

            NodeEntity existingEntity = nodeEntityWithType(nodeId, NodeType.CODE_NODE);
            existingEntity.setWorkflow(oldWorkflow);
            nodeRepository.findByIdResult = existingEntity;

            nodeService.updateNode(nodeId, validCodeRequest(newWorkflowId));

            assertSame(newWorkflow, existingEntity.getWorkflow());
        }

        @Test
        @DisplayName("TC-NS-033: updateNode – invalid node (blank name) throws ConstraintViolationException")
        void updateNode_invalidNode_throwsConstraintViolationException() {
            UUID nodeId = UUID.randomUUID();
            NodeEntity existingEntity = nodeEntityWithType(nodeId, NodeType.CODE_NODE);
            nodeRepository.findByIdResult = existingEntity;

            CreateNodeRequest badRequest = new CreateNodeRequest(
                    NodeType.CODE_NODE, "", 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class,
                    () -> nodeService.updateNode(nodeId, badRequest));
        }

        @Test
        @DisplayName("TC-NS-034: updateNode – unknown node type throws InvalidNodeTypeException")
        void updateNode_unknownNodeType_throwsInvalidNodeTypeException() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.AI_NODE, "node", 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(InvalidNodeTypeException.class,
                    () -> nodeService.updateNode(UUID.randomUUID(), request));
        }
    }

    // -----------------------------------------------------------------------
    // deleteNode
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-040 to TC-NS-042: deleteNode")
    class DeleteNode {

        @Test
        @DisplayName("TC-NS-040: deleteNode – existing node calls handler.delete then repository.deleteById")
        void deleteNode_existingNode_invokesHandlerAndRepository() {
            UUID id = UUID.randomUUID();
            NodeEntity entity = nodeEntityWithType(id, NodeType.CODE_NODE);
            nodeRepository.findByIdResult = entity;

            nodeService.deleteNode(id);

            assertEquals(id, handler.deletedId);
            assertEquals(id, nodeRepository.deletedId);
        }

        @Test
        @DisplayName("TC-NS-041: deleteNode – non-existent id throws NodeNotFoundException")
        void deleteNode_nonExistentId_throwsNodeNotFoundException() {
            assertThrows(NodeNotFoundException.class,
                    () -> nodeService.deleteNode(UUID.randomUUID()));
        }

        @Test
        @DisplayName("TC-NS-042: deleteNode – handler.delete receives the same id as the node")
        void deleteNode_handlerReceivesCorrectId() {
            UUID id = UUID.randomUUID();
            nodeRepository.findByIdResult = nodeEntityWithType(id, NodeType.CODE_NODE);

            nodeService.deleteNode(id);

            assertEquals(id, handler.deletedId);
        }
    }

    // -----------------------------------------------------------------------
    // getNodesByWorkflowId
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-050 to TC-NS-052: getNodesByWorkflowId")
    class GetNodesByWorkflowId {

        @Test
        @DisplayName("TC-NS-050: getNodesByWorkflowId – existing workflow with nodes returns mapped list")
        void getNodesByWorkflowId_existingWorkflowWithNodes_returnsMappedList() {
            UUID workflowId = UUID.randomUUID();
            NodeEntity e1 = nodeEntityWithType(UUID.randomUUID(), NodeType.CODE_NODE);
            NodeEntity e2 = nodeEntityWithType(UUID.randomUUID(), NodeType.CODE_NODE);
            nodeRepository.byWorkflowIdResult = List.of(e1, e2);
            Node n1 = codeNode();
            Node n2 = codeNode();
            handler.loadResults = new ArrayList<>(List.of(n1, n2));

            List<Node> result = nodeService.getNodesByWorkflowId(workflowId);

            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("TC-NS-051: getNodesByWorkflowId – workflow with no nodes throws NodeNotFoundException")
        void getNodesByWorkflowId_noNodes_throwsNodeNotFoundException() {
            nodeRepository.byWorkflowIdResult = List.of();

            assertThrows(NodeNotFoundException.class,
                    () -> nodeService.getNodesByWorkflowId(UUID.randomUUID()));
        }

        @Test
        @DisplayName("TC-NS-052: getNodesByWorkflowId – each node is loaded through its handler")
        void getNodesByWorkflowId_eachNodeLoadedThroughHandler() {
            UUID workflowId = UUID.randomUUID();
            NodeEntity entity = nodeEntityWithType(UUID.randomUUID(), NodeType.CODE_NODE);
            nodeRepository.byWorkflowIdResult = List.of(entity);
            Node expected = codeNode();
            handler.loadResults = new ArrayList<>(List.of(expected));

            List<Node> result = nodeService.getNodesByWorkflowId(workflowId);

            assertSame(expected, result.get(0));
        }
    }

    // -----------------------------------------------------------------------
    // Boundary / Validation
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TC-NS-060 to TC-NS-067: Node field boundary validation")
    class BoundaryValidation {

        @Test
        @DisplayName("TC-NS-060: createNode – name of exactly 2 chars passes validation")
        void createNode_nameTwoChars_passes() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "AB", 0, 0, null, true, 10, 0, 0, null, Map.of());
            nodeRepository.generatedId = UUID.randomUUID();

            assertDoesNotThrow(() -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-061: createNode – name of 1 char violates @Size(min=2) constraint")
        void createNode_nameOneChar_throwsConstraintViolation() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "A", 0, 0, null, true, 10, 0, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-062: createNode – timeout of 3600 (max boundary) passes validation")
        void createNode_timeoutAtMaxBoundary_passes() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, null, true, 3600, 0, 0, null, Map.of());
            nodeRepository.generatedId = UUID.randomUUID();

            assertDoesNotThrow(() -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-063: createNode – timeout of 3601 (above max) triggers ConstraintViolationException")
        void createNode_timeoutAboveMax_throwsConstraintViolation() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, null, true, 3601, 0, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-064: createNode – maxRetries of 25 (max boundary) passes validation")
        void createNode_maxRetriesAtBoundary_passes() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, null, true, 10, 25, 0, null, Map.of());
            nodeRepository.generatedId = UUID.randomUUID();

            assertDoesNotThrow(() -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-065: createNode – maxRetries of 26 (above max) triggers ConstraintViolationException")
        void createNode_maxRetriesAboveMax_throwsConstraintViolation() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, null, true, 10, 26, 0, null, Map.of());

            assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-066: createNode – positionX of 0 (min boundary) passes validation")
        void createNode_positionXAtMinBoundary_passes() {
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, null, true, 10, 0, 0, null, Map.of());
            nodeRepository.generatedId = UUID.randomUUID();

            assertDoesNotThrow(() -> nodeService.createNode(request));
        }

        @Test
        @DisplayName("TC-NS-067: createNode – description of 5000 chars (max boundary) passes validation")
        void createNode_descriptionAtMaxBoundary_passes() {
            String longDesc = "A".repeat(5000);
            CreateNodeRequest request = new CreateNodeRequest(
                    NodeType.CODE_NODE, "Node", 0, 0, longDesc, true, 10, 0, 0, null, Map.of());
            nodeRepository.generatedId = UUID.randomUUID();

            assertDoesNotThrow(() -> nodeService.createNode(request));
        }
    }

    // -----------------------------------------------------------------------
    // Internal helper factories
    // -----------------------------------------------------------------------

    private static WorkflowEntity workflowWithId(UUID id) {
        WorkflowEntity wf = new WorkflowEntity();
        wf.setId(id);
        return wf;
    }

    private static NodeEntity nodeEntityWithType(UUID id, NodeType type) {
        NodeEntity entity = new NodeEntity();
        entity.setId(id);
        entity.setType(type);
        return entity;
    }

    private static Node codeNode() {
        NodeFields fields = new NodeFields("Node", 0, 0, null, true, 10, 0, 0);
        return new CodeNode(fields, CodingLaguageEnum.JAVA, "System.out.println(\"ok\");");
    }

    // -----------------------------------------------------------------------
    // Stubs
    // -----------------------------------------------------------------------

    private static class CodeNodeCreatorStub extends NodeCreator {

        @Override
        public NodeType getType() {
            return NodeType.CODE_NODE;
        }

        @Override
        protected Node createNode(CreateNodeRequest request, NodeFields fields) {
            CodingLaguageEnum language = request.getConfig() != null
                    ? CodingLaguageEnum.from((String) request.getConfig()
                            .getOrDefault("language", CodingLaguageEnum.JAVA.getValue()))
                    : CodingLaguageEnum.JAVA;
            String content = request.getConfig() != null
                    ? (String) request.getConfig().getOrDefault("content", "//empty")
                    : "//empty";
            return new CodeNode(fields, language, content);
        }
    }

    private static class RecordingHandler implements NodePersistenceHandler {

        NodeEntity savedEntity;
        NodeEntity updatedEntity;
        UUID deletedId;
        Node loadResult;
        NodeEntity loadedEntity;
        List<Node> loadResults = new ArrayList<>();

        void reset() {
            savedEntity = null;
            updatedEntity = null;
            deletedId = null;
            loadResult = null;
            loadedEntity = null;
            loadResults = new ArrayList<>();
        }

        @Override
        public NodeType getType() {
            return NodeType.CODE_NODE;
        }

        @Override
        public void save(Node domain, NodeEntity nodeEntity) {
            this.savedEntity = nodeEntity;
        }

        @Override
        public Node load(NodeEntity nodeEntity) {
            this.loadedEntity = nodeEntity;
            if (!loadResults.isEmpty()) {
                return loadResults.remove(0);
            }
            if (loadResult != null) {
                return loadResult;
            }
            NodeFields fields = new NodeFields("Loaded Node", 0, 0, null, true, 0, 0, 0);
            return new CodeNode(fields, CodingLaguageEnum.JAVA, "// loaded");
        }

        @Override
        public void update(Node domain, NodeEntity nodeEntity) {
            this.updatedEntity = nodeEntity;
        }

        @Override
        public void delete(UUID id) {
            this.deletedId = id;
        }
    }

    private static class RecordingNodeRepository {

        NodeEntity savedEntity;
        NodeEntity findByIdResult;
        UUID generatedId;
        UUID deletedId;
        List<NodeEntity> allEntities = List.of();
        List<NodeEntity> byWorkflowIdResult = List.of();

        void reset() {
            savedEntity = null;
            findByIdResult = null;
            generatedId = null;
            deletedId = null;
            allEntities = List.of();
            byWorkflowIdResult = List.of();
        }

        NodeRepository repository() {
            return (NodeRepository) Proxy.newProxyInstance(
                    NodeRepository.class.getClassLoader(),
                    new Class<?>[] { NodeRepository.class },
                    (proxy, method, args) -> switch (method.getName()) {
                        case "save" -> {
                            NodeEntity entity = (NodeEntity) args[0];
                            if (entity.getId() == null && generatedId != null) {
                                entity.setId(generatedId);
                            }
                            savedEntity = entity;
                            yield entity;
                        }
                        case "findById" -> Optional.ofNullable(findByIdResult);
                        case "findAll" -> new ArrayList<>(allEntities);
                        case "findByWorkflowId" -> new ArrayList<>(byWorkflowIdResult);
                        case "deleteById" -> {
                            deletedId = (UUID) args[0];
                            yield null;
                        }
                        case "toString" -> "RecordingNodeRepository";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static class RecordingWorkflowRepository {

        private final Map<UUID, WorkflowEntity> workflows = new HashMap<>();

        void add(WorkflowEntity workflow) {
            workflows.put(workflow.getId(), workflow);
        }

        WorkflowRepository repository() {
            return (WorkflowRepository) Proxy.newProxyInstance(
                    WorkflowRepository.class.getClassLoader(),
                    new Class<?>[] { WorkflowRepository.class },
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findById" -> Optional.ofNullable(workflows.get((UUID) args[0]));
                        case "toString" -> "RecordingWorkflowRepository";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
