package com.flabs.compile_service.proxy;

import java.util.List;
import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.LlmModelResponse;
import com.flabs.compile_service.model.WorkflowResponse;

@FeignClient(name = "workflow-service", url = "${workflow-service.url:}")
public interface WorkflowServiceProxy {

    @GetMapping("/nodes/workflow/{workflowId}")
    ResponseEntity<List<NodeResponse>> getNodesByWorkflowId(@PathVariable UUID workflowId);

    @GetMapping("/workflows/{id}")
    ResponseEntity<WorkflowResponse> findByWorkflowId(@PathVariable UUID id);

    @GetMapping("/nodes/{id}")
    ResponseEntity<NodeResponse> findByNodeId(@PathVariable UUID id);

    @GetMapping("/llm-models/{id}")
    ResponseEntity<LlmModelResponse> findLlmModelById(@PathVariable UUID id);
}
