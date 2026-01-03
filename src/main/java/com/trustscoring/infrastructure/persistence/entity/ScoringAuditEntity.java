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
 * Entity representing audit trail for scoring decisions.
 * 
 * Every scoring decision is logged for compliance and investigation.
 * Partitioned by scored_at for performance.
 */
@Entity
@Table(name = "scoring_audit", indexes = {
    @Index(name = "idx_user_scored", columnList = "userId,scoredAt"),
    @Index(name = "idx_scored_at", columnList = "scoredAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoringAuditEntity {
    
    @Id
    @Column(columnDefinition = "UUID")
    private UUID auditId;
    
    @Column(nullable = false, columnDefinition = "UUID")
    private UUID userId;
    
    @Column(nullable = false, columnDefinition = "UUID")
    private UUID eventId;
    
    @Column(nullable = false)
    private Double score;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> ruleResults;
    
    @Column(nullable = false)
    private Integer latencyMs;
    
    @Column(nullable = false)
    private Boolean cacheHit;
    
    @Column(nullable = false)
    private Instant scoredAt;
    
    @PrePersist
    protected void onCreate() {
        if (auditId == null) {
            auditId = UUID.randomUUID();
        }
        if (scoredAt == null) {
            scoredAt = Instant.now();
        }
    }
}
