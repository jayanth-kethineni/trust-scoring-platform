package com.trustscoring.domain.engine.rules;
import java.util.Map;

import com.trustscoring.domain.engine.ScoringEngine;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;
import lombok.Builder;
import lombok.Data;

/**
 * Velocity check rule - detects unusual frequency of actions.
 * 
 * Checks if user is performing actions faster than normal.
 * Lower score = higher risk (too many actions in short time).
 */
@Data
@Builder
public class VelocityCheckRule implements ScoringEngine.ScoringRule {
    
    private String ruleName;
    private double weight;
    private int maxActionsPerHour;
    private int maxActionsPerDay;
    
    @Override
    public String getRuleType() {
        return "VELOCITY_CHECK";
    }
    
    @Override
    public TrustScore.RuleResult evaluate(UserEvent event, UserProfileEntity userProfile) {
        // Get user's recent action counts from profile
        Map<String, Object> profileData = userProfile.getProfileData();
        int actionsLastHour = getIntValue(profileData, "actionsLastHour", 0);
        int actionsLastDay = getIntValue(profileData, "actionsLastDay", 0);
        
        double ruleScore = 100.0; // Start with perfect score
        String reason = "Normal velocity";
        boolean triggered = true;
        
        // Check hourly velocity
        if (actionsLastHour > maxActionsPerHour) {
            double excessRatio = (double) actionsLastHour / maxActionsPerHour;
            ruleScore = Math.max(0, 100 - (excessRatio - 1) * 50);
            reason = String.format("High velocity: %d actions in last hour (max: %d)", 
                    actionsLastHour, maxActionsPerHour);
        }
        
        // Check daily velocity
        if (actionsLastDay > maxActionsPerDay) {
            double excessRatio = (double) actionsLastDay / maxActionsPerDay;
            double dailyScore = Math.max(0, 100 - (excessRatio - 1) * 30);
            ruleScore = Math.min(ruleScore, dailyScore);
            reason = String.format("High velocity: %d actions in last day (max: %d)", 
                    actionsLastDay, maxActionsPerDay);
        }
        
        double weightedScore = ruleScore * weight;
        
        return TrustScore.RuleResult.builder()
                .ruleName(ruleName)
                .ruleScore(ruleScore)
                .weight(weight)
                .weightedScore(weightedScore)
                .reason(reason)
                .triggered(triggered)
                .build();
    }
    
    private int getIntValue(Map<String, Object> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }
}
