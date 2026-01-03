package com.trustscoring.infrastructure.persistence.repository;

import com.trustscoring.infrastructure.persistence.entity.ScoringAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ScoringAuditRepository extends JpaRepository<ScoringAuditEntity, UUID> {
}
