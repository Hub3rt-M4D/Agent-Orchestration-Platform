package com.flabs.execution_service.proxy;

import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.AdkLlmNode;

@FeignClient(name = "compile-service", url = "${compile-service.url:}")
public interface CompileServiceProxy {
    @GetMapping("/compile/workflow/{workflowId}")
    CompiledWorkflow compileWorkflow(@PathVariable UUID workflowId);

    @GetMapping("/compile/node/{nodeId}")
    AdkLlmNode compileNode(@PathVariable UUID nodeId);

    @GetMapping("/compile/node/{nodeId}/execution")
    CompiledNode compileNodeForExecution(@PathVariable UUID nodeId);
}
