package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class McpServerService {

    private static final Logger log = LoggerFactory.getLogger(McpServerService.class);

    private final McpServerRepository repository;
    private final McpToolPolicyRepository policyRepository;

    public McpServerService(McpServerRepository repository, McpToolPolicyRepository policyRepository) {
        this.repository = repository;
        this.policyRepository = policyRepository;
    }

    @Transactional(readOnly = true)
    public List<McpServerResponse> findAll() {
        return repository.findAll(Sort.by("name").ascending()).stream()
                .map(McpServerResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public McpServerResponse findById(UUID id) {
        return McpServerResponse.fromEntity(requireById(id));
    }

    @Transactional
    public McpServerResponse create(McpServerRequest request) {
        validateTransport(request);
        if (repository.findByNameIgnoreCase(request.name().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An MCP server with that name already exists");
        }
        McpServerEntity entity = new McpServerEntity();
        applyRequest(entity, request);
        entity.setStatus(McpServerStatus.ACTIVE);
        McpServerResponse response = McpServerResponse.fromEntity(repository.save(entity));
        log.info("Servidor MCP registrado id={} name='{}' transport={} auth={}",
                response.id(), response.name(), response.transportType(),
                entity.getAuthHeaderName() != null ? "configured" : "none");
        return response;
    }

    @Transactional
    public McpServerResponse update(UUID id, McpServerRequest request) {
        validateTransport(request);
        McpServerEntity entity = requireById(id);
        if (repository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An MCP server with that name already exists");
        }
        applyRequest(entity, request);
        McpServerResponse response = McpServerResponse.fromEntity(repository.save(entity));
        log.info("Servidor MCP actualizado id={} name='{}' transport={}", id, response.name(), response.transportType());
        return response;
    }

    @Transactional
    public McpServerResponse updateStatus(UUID id, McpServerStatusRequest request) {
        McpServerEntity entity = requireById(id);
        McpServerStatus previous = entity.getStatus();
        entity.setStatus(request.status());
        McpServerResponse response = McpServerResponse.fromEntity(repository.save(entity));
        log.info("Estado de servidor MCP cambiado id={} name='{}' {} -> {}",
                id, entity.getName(), previous, request.status());
        return response;
    }

    @Transactional
    public void delete(UUID id) {
        McpServerEntity entity = requireById(id);
        log.info("Servidor MCP eliminado id={} name='{}' transport={}", id, entity.getName(), entity.getTransportType());
        policyRepository.deleteByServerId(id);
        repository.delete(entity);
    }

    private McpServerEntity requireById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
    }

    private void applyRequest(McpServerEntity entity, McpServerRequest request) {
        entity.setName(request.name().trim());
        entity.setDescription(request.description());
        entity.setTransportType(request.transportType());
        entity.setUrl(request.url());
        entity.setCommand(request.command());
        entity.setArgs(request.args());
        entity.setAuthHeaderName(request.authHeaderName());
        entity.setAuthSecretKey(request.authSecretKey());
        entity.setCreatedBy(request.createdBy());
    }

    private void validateTransport(McpServerRequest request) {
        if (request.transportType() == TransportType.SSE && isBlank(request.url())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "url is required for SSE transport");
        }
        if (request.transportType() == TransportType.STDIO && isBlank(request.command())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "command is required for STDIO transport");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
