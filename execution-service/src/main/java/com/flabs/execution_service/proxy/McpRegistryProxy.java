package com.flabs.execution_service.proxy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "mcp-registry-service", url = "${mcp-registry-service.url:}")
public interface McpRegistryProxy {

    @GetMapping("/mcp-servers/{id}")
    McpServerRecord findById(@PathVariable UUID id);

    @GetMapping("/mcp-servers")
    List<McpServerRecord> findAll();

    @GetMapping("/mcp-servers/{id}/tools")
    List<McpToolRecord> discoverTools(@PathVariable UUID id);

    @PostMapping("/mcp-servers/{id}/tools/{toolName}/call")
    Object callTool(@PathVariable UUID id, @PathVariable String toolName, @RequestBody Map<String, Object> arguments);

    @PostMapping("/user-connections/{id}/tools/{toolName}/call")
    Object callUserTool(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String userRole,
            @RequestHeader("X-User-Department") String userDepartment,
            @PathVariable UUID id,
            @PathVariable String toolName,
            @RequestBody Map<String, Object> arguments);

    record McpServerRecord(
            UUID id,
            String name,
            String description,
            TransportType transportType,
            String url,
            String command,
            List<String> args,
            String authHeaderName,
            String authSecretKey,
            McpServerStatus status,
            UUID createdBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    enum TransportType {
        SSE, STDIO, STREAMABLE_HTTP
    }

    enum McpServerStatus {
        ACTIVE, INACTIVE
    }

    record McpToolRecord(
            String name,
            String description,
            InputSchema inputSchema) {
    }

    record InputSchema(
            String type,
            Map<String, Object> properties,
            List<String> required) {
    }
}
