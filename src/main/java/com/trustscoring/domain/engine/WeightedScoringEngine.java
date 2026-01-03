package com.trustscoring.domain.engine;

import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Weighted scoring engine implementation.
 * 
 * Computes trust score as weighted sum of individual rule scores.
 * Formula: TrustScore = Σ(RuleScore_i × Weight_i) / Σ(Weight_i)
 * 
 * This provides explainability - we can show which rules contributed to the final score.
 */
@Slf4j
@Component
public class WeightedScoringEngine implements ScoringEngine {
    
    @Override
    public TrustScore computeScore(UserEvent event, UserProfileEntity userProfile, List<ScoringRule> rules) {
        long startTime = System.currentTimeMillis();
        
        Map<String, TrustScore.RuleResult> ruleResults = new HashMap<>();
        double totalWeightedScore = 0.0;
        double totalWeight = 0.0;
        
        // Evaluate each rule
        for (ScoringRule rule : rules) {
            try {
                TrustScore.RuleResult result = rule.evaluate(event, userProfile);
                ruleResults.put(rule.getRuleName(), result);
                
                if (result.isTriggered()) {
                    totalWeightedScore += result.getWeightedScore();
                    totalWeight += rule.getWeight();
                }
            } catch (Exception e) {
                log.error("Error evaluating rule {}: {}", rule.getRuleName(), e.getMessage());
                // Continue with other rules - don't fail entire scoring
            }
        }
        
        // Compute final score (normalized to 0-100)
        double finalScore = totalWeight > 0 ? (totalWeightedScore / totalWeight) : 50.0;
        finalScore = Math.max(0.0, Math.min(100.0, finalScore)); // Clamp to [0, 100]
        
        long latencyMs = System.currentTimeMillis() - startTime;
        
        return TrustScore.builder()
                .scoreId(UUID.randomUUID())
                .userId(event.getUserId())
                .eventId(event.getEventId())
                .score(finalScore)
                .ruleResults(ruleResults)
                .cacheHit(false) // Will be set by caller
                .latencyMs(latencyMs)
                .scoredAt(Instant.now())
                .build();
    }
}
