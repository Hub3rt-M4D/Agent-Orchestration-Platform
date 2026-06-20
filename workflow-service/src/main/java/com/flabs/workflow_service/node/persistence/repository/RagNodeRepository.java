package com.flabs.workflow_service.node.persistence.repository;

import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.specialization.RagNodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RagNodeRepository extends JpaRepository<RagNodeEntity, UUID> {
}
