# Workflow Service

Spring Boot microservice responsible for managing **Workflows** and their **Nodes**. It exposes a REST API consumed by other services in the Advanced Orchestration Platform.

---

## Architecture Overview

```
NodeController  ──►  NodeService  ──►  NodeRepository (JPA)
                          │
                          ├──►  NodeCreator (per type)
                          ├──►  NodePersistenceHandler (per type)
                          └──►  WorkflowRepository (JPA)
```

Each node type (AI, Code, Decision, RAG, Tool, Transformation, Trigger, HumanInTheLoop, WorkflowAgent) has its own `NodeCreator` and `NodePersistenceHandler`, wired automatically via the `NodeType` enum.

---

## REST Endpoints – Node

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/nodes` | Create a node |
| `GET` | `/nodes` | List all nodes |
| `GET` | `/nodes/{id}` | Get node by id |
| `PUT` | `/nodes/{id}` | Update node |
| `DELETE` | `/nodes/{id}` | Delete node |
| `GET` | `/nodes/workflow/{workflowId}` | Get nodes by workflow |

---

## Running Tests

```bash
cd workflow-service
./mvnw test
```

---

## Testing

### Approach

Tests follow the **ISTQB** principles: equivalence partitioning, boundary value analysis, and error guessing are applied to derive test cases. All unit tests are pure (no Spring context, no database) using `java.lang.reflect.Proxy` stubs for repositories and a real `javax.validation.Validator` instance to exercise bean-validation constraints.

Test file: `src/test/java/com/flabs/workflow_service/node/service/NodeServiceTest.java`

---

### Test Suite: `NodeServiceTest`

#### TC-NS-001 to TC-NS-006 — `createNode`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-001 | `createNode_validRequestWithWorkflow_returnsNodeWithGeneratedId` | Happy path: valid request with a known workflowId. Verifies the returned node carries the generated UUID and the workflow is correctly linked on the entity. | Positive |
| TC-NS-002 | `createNode_nullWorkflowId_savesNodeWithoutWorkflow` | Null workflowId is allowed; the node is persisted with no workflow association. | Positive / Boundary |
| TC-NS-003 | `createNode_unknownNodeType_throwsInvalidNodeTypeException` | Providing a `NodeType` with no registered `NodeCreator` must throw `InvalidNodeTypeException`. | Negative |
| TC-NS-004 | `createNode_workflowIdNotFound_throwsWorkflowNotFoundException` | Non-existent workflowId propagates `WorkflowNotFoundException` before any persistence occurs. | Negative |
| TC-NS-005 | `createNode_blankName_throwsConstraintViolationException` | A request whose name is blank (whitespace only) violates `@NotBlank` and must be rejected. | Negative / Validation |
| TC-NS-006 | `createNode_nameTooLong_throwsConstraintViolationException` | A name of 101 characters violates `@Size(max=100)` and must be rejected. | Negative / Boundary |

---

#### TC-NS-010 to TC-NS-011 — `findById`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-010 | `findById_existingId_returnsDomainNode` | Verifies the correct `NodePersistenceHandler` is called and the domain node returned by the handler is propagated to the caller. | Positive |
| TC-NS-011 | `findById_nonExistentId_throwsNodeNotFoundException` | A UUID that does not exist in the repository must raise `NodeNotFoundException`. | Negative |

---

#### TC-NS-020 to TC-NS-021 — `findAll`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-020 | `findAll_emptyRepository_returnsEmptyList` | Empty repository returns an empty (non-null) list. Tests zero-item boundary. | Boundary |
| TC-NS-021 | `findAll_twoNodes_returnsBothMappedNodes` | Two entities in the repository: both are loaded through the handler and the resulting list has exactly two elements. | Positive |

---

#### TC-NS-030 to TC-NS-034 — `updateNode`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-030 | `updateNode_existingNode_returnsUpdatedNodeWithSameId` | Happy path: found node is updated; returned domain node carries the same id that was passed in. | Positive |
| TC-NS-031 | `updateNode_nonExistentId_throwsNodeNotFoundException` | Non-existent node id must throw `NodeNotFoundException` without calling the handler. | Negative |
| TC-NS-032 | `updateNode_withNewWorkflowId_reassignsWorkflow` | When the update request includes a different workflowId, the entity's workflow reference must be replaced. | Positive |
| TC-NS-033 | `updateNode_invalidNode_throwsConstraintViolationException` | An update with a blank name must be rejected by bean-validation before any persistence occurs. | Negative / Validation |
| TC-NS-034 | `updateNode_unknownNodeType_throwsInvalidNodeTypeException` | A node type with no registered creator must throw `InvalidNodeTypeException` before looking up the entity. | Negative |

---

#### TC-NS-040 to TC-NS-042 — `deleteNode`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-040 | `deleteNode_existingNode_invokesHandlerAndRepository` | Verifies the delete sequence: handler.delete is called, then repository.deleteById. Both receive the correct id. | Positive |
| TC-NS-041 | `deleteNode_nonExistentId_throwsNodeNotFoundException` | Non-existent node id must throw `NodeNotFoundException`; no delete should occur. | Negative |
| TC-NS-042 | `deleteNode_handlerReceivesCorrectId` | Confirms the id forwarded to the `NodePersistenceHandler.delete` matches the requested node id. | Positive |

---

#### TC-NS-050 to TC-NS-052 — `getNodesByWorkflowId`

| Test ID | Method Name | Description | Type |
|---------|-------------|-------------|------|
| TC-NS-050 | `getNodesByWorkflowId_existingWorkflowWithNodes_returnsMappedList` | When the repository returns nodes for the given workflowId, the list is correctly loaded through handlers and returned. | Positive |
| TC-NS-051 | `getNodesByWorkflowId_noNodes_throwsNodeNotFoundException` | An empty result from the repository (workflow exists but has no nodes) must raise `NodeNotFoundException`. | Negative |
| TC-NS-052 | `getNodesByWorkflowId_eachNodeLoadedThroughHandler` | Each entity returned by the repository is passed to its handler; the mapped node instance is the one returned. | Positive |

---

#### TC-NS-060 to TC-NS-067 — Boundary Value Analysis (Node field constraints)

| Test ID | Method Name | Description | Constraint |
|---------|-------------|-------------|------------|
| TC-NS-060 | `createNode_nameTwoChars_passes` | Minimum valid name length (2 chars) is accepted. | `@Size(min=2)` |
| TC-NS-061 | `createNode_nameOneChar_throwsConstraintViolation` | One character below minimum (1 char) is rejected. | `@Size(min=2)` |
| TC-NS-062 | `createNode_timeoutAtMaxBoundary_passes` | Timeout of 3600 s (upper boundary) is accepted. | `@Max(3600)` |
| TC-NS-063 | `createNode_timeoutAboveMax_throwsConstraintViolation` | Timeout of 3601 s (one above max) is rejected. | `@Max(3600)` |
| TC-NS-064 | `createNode_maxRetriesAtBoundary_passes` | maxRetries of 25 (upper boundary) is accepted. | `@Max(25)` |
| TC-NS-065 | `createNode_maxRetriesAboveMax_throwsConstraintViolation` | maxRetries of 26 (one above max) is rejected. | `@Max(25)` |
| TC-NS-066 | `createNode_positionXAtMinBoundary_passes` | positionX of 0 (minimum boundary) is accepted. | `@Min(0)` |
| TC-NS-067 | `createNode_descriptionAtMaxBoundary_passes` | Description of exactly 5000 chars (upper boundary) is accepted. | `@Size(max=5000)` |

---

### Coverage Summary

| Area | Tests |
|------|-------|
| `createNode` – happy paths | TC-NS-001, TC-NS-002 |
| `createNode` – error paths | TC-NS-003, TC-NS-004, TC-NS-005, TC-NS-006 |
| `findById` | TC-NS-010, TC-NS-011 |
| `findAll` | TC-NS-020, TC-NS-021 |
| `updateNode` | TC-NS-030 – TC-NS-034 |
| `deleteNode` | TC-NS-040 – TC-NS-042 |
| `getNodesByWorkflowId` | TC-NS-050 – TC-NS-052 |
| Boundary value analysis | TC-NS-060 – TC-NS-067 |
| **Total** | **24 test cases** |
