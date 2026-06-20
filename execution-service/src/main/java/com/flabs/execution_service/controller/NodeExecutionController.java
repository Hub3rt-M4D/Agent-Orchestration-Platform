package com.flabs.execution_service.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.service.NodeExecutionService;

@RestController
@RequestMapping("/execute/node")
public class NodeExecutionController {

    private final NodeExecutionService nodeExecutionService;

    public NodeExecutionController(NodeExecutionService nodeExecutionService) {
        this.nodeExecutionService = nodeExecutionService;
    }

    @PostMapping("/{nodeId}")
    public String executeNode(
            @PathVariable UUID nodeId,
            @RequestBody WorkflowExecutionRequest request) {
        return nodeExecutionService.execute(nodeId, request);
    }
}
