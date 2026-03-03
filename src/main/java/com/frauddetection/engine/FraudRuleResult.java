package com.frauddetection.engine;

import lombok.Builder;
import lombok.Data;

/**
 * Represents the outcome of a single fraud rule evaluation.
 * Each rule contributes a score and a reason to the overall fraud decision.
 */
@Data
@Builder
public class FraudRuleResult {

    private final String ruleName;
    private final boolean triggered;
    private final int scoreContribution;
    private final String reason;
    private final RiskLevel riskLevel;

    public enum RiskLevel {
        NONE, LOW, MEDIUM, HIGH, CRITICAL
    }

    public static FraudRuleResult pass(String ruleName) {
        return FraudRuleResult.builder()
                .ruleName(ruleName)
                .triggered(false)
                .scoreContribution(0)
                .reason(null)
                .riskLevel(RiskLevel.NONE)
                .build();
    }

    public static FraudRuleResult trigger(String ruleName, int score, String reason, RiskLevel riskLevel) {
        return FraudRuleResult.builder()
                .ruleName(ruleName)
                .triggered(true)
                .scoreContribution(score)
                .reason(reason)
                .riskLevel(riskLevel)
                .build();
    }
}
