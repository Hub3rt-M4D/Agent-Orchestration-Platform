package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mcp-servers")
public class McpServerController {

    private final McpServerService service;
    private final McpDiscoveryService discoveryService;
    private final McpToolPolicyService policyService;

    public McpServerController(
            McpServerService service,
            McpDiscoveryService discoveryService,
            McpToolPolicyService policyService) {
        this.service = service;
        this.discoveryService = discoveryService;
        this.policyService = policyService;
    }

    @GetMapping
    public ResponseEntity<List<McpServerResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<McpServerResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<McpServerResponse> create(@Validated @RequestBody McpServerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<McpServerResponse> update(@PathVariable UUID id,
            @Validated @RequestBody McpServerRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<McpServerResponse> updateStatus(@PathVariable UUID id,
            @Validated @RequestBody McpServerStatusRequest request) {
        return ResponseEntity.ok(service.updateStatus(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/tools")
    public ResponseEntity<List<McpToolResponse>> discoverTools(@PathVariable UUID id) {
        return ResponseEntity.ok(discoveryService.discoverTools(id));
    }

    @PostMapping("/{id}/tools/{toolName}/call")
    public ResponseEntity<Object> callTool(
            @PathVariable UUID id,
            @PathVariable String toolName,
            @RequestBody Map<String, Object> arguments) {
        return ResponseEntity.ok(discoveryService.callTool(id, toolName, arguments));
    }

    @GetMapping("/{id}/policies")
    public ResponseEntity<List<McpToolPolicyResponse>> findPolicies(@PathVariable UUID id) {
        return ResponseEntity.ok(policyService.findByServer(id));
    }

    @PostMapping("/{id}/policies")
    public ResponseEntity<McpToolPolicyResponse> createPolicy(
            @PathVariable UUID id,
            @Validated @RequestBody McpToolPolicyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(policyService.create(id, request));
    }

    @PutMapping("/{id}/policies/{policyId}")
    public ResponseEntity<McpToolPolicyResponse> updatePolicy(
            @PathVariable UUID id,
            @PathVariable UUID policyId,
            @Validated @RequestBody McpToolPolicyRequest request) {
        return ResponseEntity.ok(policyService.update(id, policyId, request));
    }

    @DeleteMapping("/{id}/policies/{policyId}")
    public ResponseEntity<Void> deletePolicy(
            @PathVariable UUID id,
            @PathVariable UUID policyId) {
        policyService.delete(id, policyId);
        return ResponseEntity.noContent().build();
    }
}
