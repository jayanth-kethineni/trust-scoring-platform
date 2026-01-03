package com.trustscoring.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Entity representing a scoring rule configuration.
 * 
 * Rules are configurable and can be updated without code deployment.
 */
@Entity
@Table(name = "scoring_rules")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoringRuleEntity {
    
    @Id
    @Column(columnDefinition = "UUID")
    private UUID ruleId;
    
    @Column(nullable = false, length = 100)
    private String ruleName;
    
    @Column(nullable = false, length = 50)
    private String ruleType;
    
   @Column(nullable = false)
    private Double weight;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> config;
    
    @Column(nullable = false)
    private Integer version;
    
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
    
    @Column(nullable = false)
    private Instant createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (version == null) {
            version = 1;
        }
    }
}
