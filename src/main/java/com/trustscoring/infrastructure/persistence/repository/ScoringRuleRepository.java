package com.trustscoring.infrastructure.persistence.repository;

import com.trustscoring.infrastructure.persistence.entity.ScoringRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ScoringRuleRepository extends JpaRepository<ScoringRuleEntity, UUID> {
    
    List<ScoringRuleEntity> findByActiveTrue();
}
