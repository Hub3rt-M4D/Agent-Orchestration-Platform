package com.flabs.workflow_service.node.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flabs.workflow_service.node.persistence.entity.specialization.ParallelExecutionNodeEntity;

@Repository
public interface ParallelExecutionNodeRepository extends JpaRepository<ParallelExecutionNodeEntity, UUID> {
}
