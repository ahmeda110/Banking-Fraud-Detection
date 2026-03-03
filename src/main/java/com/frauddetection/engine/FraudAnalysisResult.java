package com.frauddetection.engine;

import com.frauddetection.model.FraudDecision;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Aggregated result of running all fraud rules against a transaction.
 */
@Data
@Builder
public class FraudAnalysisResult {

    private final String transactionId;
    private final int totalRiskScore;
    private final FraudDecision decision;
    private final List<FraudRuleResult> ruleResults;
    private final long processingTimeMs;

    /**
     * Returns only the rules that were triggered (found suspicious patterns).
     */
    public List<FraudRuleResult> getTriggeredRules() {
        return ruleResults.stream()
                .filter(FraudRuleResult::isTriggered)
                .collect(Collectors.toList());
    }

    /**
     * Returns a comma-separated summary of all triggered rule names and reasons.
     */
    public String buildReasonSummary() {
        return getTriggeredRules().stream()
                .map(r -> r.getRuleName() + ": " + r.getReason())
                .collect(Collectors.joining(" | "));
    }

    /**
     * Returns triggered rule names as a compact string for storage.
     */
    public String buildTriggeredRuleNames() {
        return getTriggeredRules().stream()
                .map(FraudRuleResult::getRuleName)
                .collect(Collectors.joining(", "));
    }

    public boolean isFraudulent() {
        return decision == FraudDecision.BLOCK;
    }

    public boolean requiresReview() {
        return decision == FraudDecision.REVIEW;
    }
}
