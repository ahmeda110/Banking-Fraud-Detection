package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;

/**
 * Strategy interface for fraud detection rules.
 *
 * <p>Each rule evaluates a specific fraud signal (e.g. velocity, geo-anomaly)
 * and returns a {@link FraudRuleResult} with a risk score contribution and reason.
 *
 * <p>Rules are designed to be stateless and independently testable.
 * New rules can be added without modifying the engine — only registration is needed.
 */
public interface FraudRule {

    /**
     * @return human-readable name identifying this rule
     */
    String getName();

    /**
     * Evaluate the rule against the given context.
     *
     * @param context all data needed for evaluation
     * @return the result, never null
     */
    FraudRuleResult evaluate(FraudAnalysisContext context);

    /**
     * @return whether this rule is currently active
     */
    default boolean isEnabled() {
        return true;
    }
}
