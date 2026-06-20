package com.flabs.workflow_service.llm;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LlmModelService {

    private static final UUID DEFAULT_MODEL_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final LlmModelRepository repository;

    public LlmModelService(LlmModelRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<LlmModelResponse> findAll() {
        return repository.findAll(Sort.by("name").ascending()).stream()
                .map(LlmModelResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LlmModelResponse> findActive() {
        return repository.findByStatus(LlmModelStatus.ACTIVE, Sort.by("name").ascending()).stream()
                .map(LlmModelResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LlmModelResponse findById(UUID id) {
        return LlmModelResponse.from(entityById(id));
    }

    @Transactional
    public LlmModelResponse create(LlmModelRequest request) {
        if (repository.findByNameIgnoreCase(request.name().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LLM model name already exists");
        }
        if (repository.findByProviderModelIgnoreCase(request.providerModel().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Provider model already exists");
        }

        LlmModelEntity entity = new LlmModelEntity();
        apply(entity, request);
        return save(entity);
    }

    @Transactional
    public LlmModelResponse update(UUID id, LlmModelRequest request) {
        LlmModelEntity entity = entityById(id);
        repository.findByNameIgnoreCase(request.name().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "LLM model name already exists");
                });
        repository.findByProviderModelIgnoreCase(request.providerModel().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Provider model already exists");
                });
        apply(entity, request);
        return save(entity);
    }

    @Transactional
    public LlmModelResponse updateStatus(UUID id, LlmModelStatus status) {
        LlmModelEntity entity = entityById(id);
        entity.setStatus(status);
        return LlmModelResponse.from(repository.save(entity));
    }

    @Transactional
    public void delete(UUID id) {
        entityById(id);
        repository.deleteById(id);
    }

    @Transactional
    public void seedDefaults() {
        LlmModelEntity entity = repository.findById(DEFAULT_MODEL_ID)
                .or(() -> repository.findByProviderModelIgnoreCase("gemini-2.5-flash"))
                .orElseGet(LlmModelEntity::new);
        if (entity.getId() == null) {
            entity.setId(DEFAULT_MODEL_ID);
        }
        entity.setName("Gemini Flash 2.5");
        entity.setProvider(LlmProvider.GOOGLE);
        entity.setProviderModel("gemini-2.5-flash");
        entity.setDescription("Modelo base para nodos LLM de baja latencia.");
        entity.setContextWindow(1_000_000);
        entity.setMaxOutputTokens(65_536);
        entity.setSupportsTools(true);
        entity.setSupportsJson(true);
        entity.setStatus(LlmModelStatus.ACTIVE);
        repository.save(entity);
    }

    private LlmModelEntity entityById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LLM model not found"));
    }

    private void apply(LlmModelEntity entity, LlmModelRequest request) {
        entity.setName(request.name().trim());
        entity.setProvider(request.provider());
        entity.setProviderModel(request.providerModel().trim());
        entity.setDescription(trimToNull(request.description()));
        entity.setContextWindow(request.contextWindow());
        entity.setMaxOutputTokens(request.maxOutputTokens());
        entity.setSupportsTools(Boolean.TRUE.equals(request.supportsTools()));
        entity.setSupportsJson(Boolean.TRUE.equals(request.supportsJson()));
        entity.setStatus(request.status() == null ? LlmModelStatus.ACTIVE : request.status());
        if (entity.getCreatedBy() == null) {
            entity.setCreatedBy(request.createdBy());
        }
    }

    private LlmModelResponse save(LlmModelEntity entity) {
        try {
            return LlmModelResponse.from(repository.save(entity));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LLM model already exists", e);
        }
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
