package com.trustscoring.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain model representing a computed trust score.
 * 
 * Contains the final score, rule evaluation results, and metadata for explainability.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrustScore {
    
    private UUID scoreId;
    private UUID userId;
    private UUID eventId;
    private double score;
    private Map<String, RuleResult> ruleResults;
    private boolean cacheHit;
    private long latencyMs;
    private Instant scoredAt;
    
    /**
     * Nested class representing individual rule evaluation result
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleResult {
        private String ruleName;
        private double ruleScore;
        private double weight;
        private double weightedScore;
        private String reason;
        private boolean triggered;
    }
    
    /**
     * Get the risk level based on score
     */
    public RiskLevel getRiskLevel() {
        if (score >= 80) return RiskLevel.LOW;
        if (score >= 60) return RiskLevel.MEDIUM;
        if (score >= 40) return RiskLevel.HIGH;
        return RiskLevel.CRITICAL;
    }
    
    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}
