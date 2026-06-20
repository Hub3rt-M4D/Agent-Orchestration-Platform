package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/user-connections")
public class UserMcpConnectionController {

    private final UserMcpConnectionService service;

    public UserMcpConnectionController(UserMcpConnectionService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<UserMcpConnectionResponse>> findAvailable(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Department", required = false) String department) {
        return ResponseEntity.ok(service.findAvailable(parseUserId(userId), role, department));
    }

    @PostMapping("/{serverId}")
    public ResponseEntity<UserMcpConnectionResponse> upsert(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Department", required = false) String department,
            @PathVariable UUID serverId,
            @Validated @RequestBody UserMcpConnectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.upsert(parseUserId(userId), role, department, serverId, request));
    }

    @DeleteMapping("/{serverId}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable UUID serverId) {
        service.delete(parseUserId(userId), serverId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{serverId}/tools/{toolName}/call")
    public ResponseEntity<Object> callTool(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Department", required = false) String department,
            @PathVariable UUID serverId,
            @PathVariable String toolName,
            @RequestBody Map<String, Object> arguments) {
        return ResponseEntity.ok(service.callTool(parseUserId(userId), role, department, serverId, toolName, arguments));
    }

    private UUID parseUserId(String value) {
        try {
            return UUID.fromString(value);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing user context");
        }
    }
}
