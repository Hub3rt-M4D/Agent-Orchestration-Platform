package com.flabs.compile_service.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.compile_service.compiler.node.NodeCompiler;
import com.flabs.compile_service.compiler.workflow.WorkflowCompiler;
import com.flabs.compile_service.model.AdkLlmNode;
import com.flabs.compile_service.model.compiled.CompiledNode;
import com.flabs.compile_service.model.compiled.CompiledWorkflow;

@RestController
@RequestMapping("/compile")
public class CompilerController {

    private final WorkflowCompiler workflowCompiler;
    private final NodeCompiler nodeCompiler;

    public CompilerController(WorkflowCompiler workflowCompiler, NodeCompiler nodeCompiler) {
        this.workflowCompiler = workflowCompiler;
        this.nodeCompiler = nodeCompiler;
    }

    @GetMapping("/workflow/{workflowId}")
    public CompiledWorkflow compileWorkflow(@PathVariable UUID workflowId) {
        return workflowCompiler.compile(workflowId);
    }

    @GetMapping("/node/{nodeId}")
    public AdkLlmNode compileNode(@PathVariable UUID nodeId) {
        return nodeCompiler.compile(nodeId);
    }

    @GetMapping("/node/{nodeId}/execution")
    public CompiledNode compileNodeForExecution(@PathVariable UUID nodeId) {
        return nodeCompiler.compileForExecution(nodeId);
    }
}
