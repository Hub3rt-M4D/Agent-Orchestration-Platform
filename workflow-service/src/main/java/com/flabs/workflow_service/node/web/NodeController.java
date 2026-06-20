package com.flabs.workflow_service.node.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.workflow_service.node.service.NodeService;
import com.flabs.workflow_service.node.domain.Node;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/nodes")
public class NodeController {

    private final NodeService nodeService;

    public NodeController(NodeService nodeService) {
        this.nodeService = nodeService;
    }

    @PostMapping
    public ResponseEntity<Node> createNode(@Valid @RequestBody CreateNodeRequest request) {
        Node created = nodeService.createNode(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Node>> findAll() {
        return ResponseEntity.ok(nodeService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Node> findByNodeId(@PathVariable UUID id) {
        return ResponseEntity.ok(nodeService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Node> updateNode(@PathVariable UUID id, @Valid @RequestBody CreateNodeRequest request) {
        return ResponseEntity.ok(nodeService.updateNode(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNode(@PathVariable UUID id) {
        nodeService.deleteNode(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/workflow/{workflowId}")
    public ResponseEntity<List<Node>> getByWorkflowId(@PathVariable UUID workflowId) {
        return ResponseEntity.ok(nodeService.getNodesByWorkflowId(workflowId));
    }
}
