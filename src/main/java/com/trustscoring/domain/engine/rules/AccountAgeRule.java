package com.trustscoring.domain.engine.rules;

import com.trustscoring.domain.engine.ScoringEngine;
import com.trustscoring.domain.model.TrustScore;
import com.trustscoring.domain.model.UserEvent;
import com.trustscoring.infrastructure.persistence.entity.UserProfileEntity;
import lombok.Builder;
import lombok.Data;

import java.time.Duration;
import java.time.Instant;

/**
 * Account age rule - newer accounts are higher risk.
 * 
 * Scores based on how long the account has existed.
 * Newer accounts get lower scores.
 */
@Data
@Builder
public class AccountAgeRule implements ScoringEngine.ScoringRule {
    
    private String ruleName;
    private double weight;
    private long minTrustedAgeDays; // Days until account is fully trusted
    
    @Override
    public String getRuleType() {
        return "ACCOUNT_AGE";
    }
    
    @Override
    public TrustScore.RuleResult evaluate(UserEvent event, UserProfileEntity userProfile) {
        Instant accountCreated = userProfile.getCreatedAt();
        Instant now = Instant.now();
        
        long accountAgeDays = Duration.between(accountCreated, now).toDays();
        
        double ruleScore;
        String reason;
        
        if (accountAgeDays >= minTrustedAgeDays) {
            ruleScore = 100.0;
            reason = String.format("Established account: %d days old", accountAgeDays);
        } else {
            // Linear scaling: 0 days = 50 score, minTrustedAgeDays = 100 score
            ruleScore = 50.0 + (50.0 * accountAgeDays / minTrustedAgeDays);
            reason = String.format("New account: %d days old (trusted at %d days)", 
                    accountAgeDays, minTrustedAgeDays);
        }
        
        double weightedScore = ruleScore * weight;
        
        return TrustScore.RuleResult.builder()
                .ruleName(ruleName)
                .ruleScore(ruleScore)
                .weight(weight)
                .weightedScore(weightedScore)
                .reason(reason)
                .triggered(true)
                .build();
    }
}
