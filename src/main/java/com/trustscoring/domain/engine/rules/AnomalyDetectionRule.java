package com.trustscoring.domain.engine.rules;
import java.util.Map;


import com.trustscoring.domain.engine.ScoringEngine;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;
import lombok.Builder;
import lombok.Data;

/**
 * Anomaly detection rule - detects unusual behavior patterns.
 * 
 * Compares current event properties against user's historical averages.
 * Lower score = higher deviation from normal behavior.
 */
@Data
@Builder
public class AnomalyDetectionRule implements ScoringEngine.ScoringRule {
    
    private String ruleName;
    private double weight;
    private double deviationThreshold; // Standard deviations from mean
    
    @Override
    public String getRuleType() {
        return "ANOMALY_DETECTION";
    }
    
    @Override
    public TrustScore.RuleResult evaluate(UserEvent event, UserProfileEntity userProfile) {
        Map<String, Object> profileData = userProfile.getProfileData();
        
        double ruleScore = 100.0;
        String reason = "Normal behavior";
        boolean triggered = true;
        
        // Check transaction amount anomaly (if present)
        Double eventAmount = event.getPropertyAsDouble("amount");
        if (eventAmount != null) {
            double avgAmount = getDoubleValue(profileData, "avgTransactionAmount", 100.0);
            double stdDevAmount = getDoubleValue(profileData, "stdDevTransactionAmount", 50.0);
            
            double zScore = Math.abs((eventAmount - avgAmount) / stdDevAmount);
            
            if (zScore > deviationThreshold) {
                ruleScore = Math.max(0, 100 - (zScore - deviationThreshold) * 20);
                reason = String.format("Unusual amount: %.2f (avg: %.2f, z-score: %.2f)", 
                        eventAmount, avgAmount, zScore);
            }
        }
        
        // Check location anomaly (if present)
        String eventLocation = event.getPropertyAsString("location");
        String usualLocation = (String) profileData.get("usualLocation");
        
        if (eventLocation != null && usualLocation != null && !eventLocation.equals(usualLocation)) {
            double locationScore = 70.0; // Moderate risk for location change
            ruleScore = Math.min(ruleScore, locationScore);
            reason = String.format("Unusual location: %s (usual: %s)", eventLocation, usualLocation);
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
    
    private double getDoubleValue(Map<String, Object> map, String key, double defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return defaultValue;
    }
}
