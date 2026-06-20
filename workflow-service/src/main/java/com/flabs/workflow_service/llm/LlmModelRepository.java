package com.flabs.workflow_service.llm;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LlmModelRepository extends JpaRepository<LlmModelEntity, UUID> {

    Optional<LlmModelEntity> findByNameIgnoreCase(String name);

    Optional<LlmModelEntity> findByProviderModelIgnoreCase(String providerModel);

    List<LlmModelEntity> findByStatus(LlmModelStatus status, Sort sort);
}
