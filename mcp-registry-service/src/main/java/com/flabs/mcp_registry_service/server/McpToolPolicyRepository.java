package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McpToolPolicyRepository extends JpaRepository<McpToolPolicyEntity, UUID> {

    List<McpToolPolicyEntity> findByServerId(UUID serverId, Sort sort);

    long deleteByServerId(UUID serverId);
}
