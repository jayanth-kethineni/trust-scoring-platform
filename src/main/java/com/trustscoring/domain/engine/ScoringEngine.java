package com.trustscoring.domain.engine;

import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;

import java.util.List;

/**
 * Core scoring engine interface.
 * 
 * Implements rule-based weighted scoring with explainability.
 */
public interface ScoringEngine {
    
    /**
     * Compute trust score for a user event.
     * 
     * @param event The user event to score
     * @param userProfile The user's profile (from cache or database)
     * @param rules Active scoring rules
     * @return Computed trust score with rule evaluation details
     */
    TrustScore computeScore(UserEvent event, UserProfileEntity userProfile, List<ScoringRule> rules);
    
    /**
     * Scoring rule interface
     */
    interface ScoringRule {
        String getRuleName();
        String getRuleType();
        double getWeight();
        TrustScore.RuleResult evaluate(UserEvent event, UserProfileEntity userProfile);
    }
}
