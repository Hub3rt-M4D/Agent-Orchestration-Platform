package com.flabs.workflow_service.node.persistence.repository;

import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.specialization.DecisionNodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DecisionNodeRepository extends JpaRepository<DecisionNodeEntity, UUID> {
}
