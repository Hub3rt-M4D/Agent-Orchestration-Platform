package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class McpToolPolicyService {

    private final McpServerRepository serverRepository;
    private final McpToolPolicyRepository policyRepository;

    public McpToolPolicyService(
            McpServerRepository serverRepository,
            McpToolPolicyRepository policyRepository) {
        this.serverRepository = serverRepository;
        this.policyRepository = policyRepository;
    }

    @Transactional(readOnly = true)
    public List<McpToolPolicyResponse> findByServer(UUID serverId) {
        requireServer(serverId);
        return policyRepository.findByServerId(serverId,
                Sort.by("principalType").ascending()
                        .and(Sort.by("principalId").ascending())
                        .and(Sort.by("toolName").ascending()))
                .stream()
                .map(McpToolPolicyResponse::fromEntity)
                .toList();
    }

    @Transactional
    public McpToolPolicyResponse create(UUID serverId, McpToolPolicyRequest request) {
        McpServerEntity server = requireServer(serverId);
        McpToolPolicyEntity entity = new McpToolPolicyEntity();
        entity.setServer(server);
        applyRequest(entity, request);
        return McpToolPolicyResponse.fromEntity(policyRepository.save(entity));
    }

    @Transactional
    public McpToolPolicyResponse update(UUID serverId, UUID policyId, McpToolPolicyRequest request) {
        requireServer(serverId);
        McpToolPolicyEntity entity = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP policy not found"));
        if (!entity.getServer().getId().equals(serverId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP policy not found");
        }
        applyRequest(entity, request);
        return McpToolPolicyResponse.fromEntity(policyRepository.save(entity));
    }

    @Transactional
    public void delete(UUID serverId, UUID policyId) {
        requireServer(serverId);
        McpToolPolicyEntity entity = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP policy not found"));
        if (!entity.getServer().getId().equals(serverId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP policy not found");
        }
        policyRepository.delete(entity);
    }

    private McpServerEntity requireServer(UUID serverId) {
        return serverRepository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
    }

    private void applyRequest(McpToolPolicyEntity entity, McpToolPolicyRequest request) {
        entity.setToolName(trimToNull(request.toolName()));
        entity.setPrincipalType(request.principalType());
        entity.setPrincipalId(request.principalId().trim());
        entity.setPermission(request.permission());
        entity.setEnabled(request.enabled() == null || request.enabled());
        entity.setCreatedBy(request.createdBy());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
