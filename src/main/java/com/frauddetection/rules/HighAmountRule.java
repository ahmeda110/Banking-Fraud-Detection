package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.AccountProfile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * High Amount Rule: detects transactions that are significantly above
 * either absolute thresholds or the account's personal spending baseline.
 *
 * <p>Combines global thresholds with per-account profiling for higher accuracy.
 */
@Component
public class HighAmountRule implements FraudRule {

    @Value("${fraud.engine.amount.high.threshold:10000.00}")
    private BigDecimal highThreshold;

    @Value("${fraud.engine.amount.very.high.threshold:50000.00}")
    private BigDecimal veryHighThreshold;

    private static final BigDecimal ANOMALY_MULTIPLIER = new BigDecimal("5.0");

    @Override
    public String getName() {
        return "HIGH_AMOUNT";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        BigDecimal amount = context.getTransaction().getAmount();

        // Absolute threshold — very high amount
        if (amount.compareTo(veryHighThreshold) >= 0) {
            return FraudRuleResult.trigger(
                    getName(),
                    45,
                    String.format("Transaction amount $%.2f exceeds very high threshold of $%.2f",
                            amount, veryHighThreshold),
                    FraudRuleResult.RiskLevel.CRITICAL
            );
        }

        // Absolute threshold — high amount
        if (amount.compareTo(highThreshold) >= 0) {
            return FraudRuleResult.trigger(
                    getName(),
                    20,
                    String.format("Transaction amount $%.2f exceeds high threshold of $%.2f",
                            amount, highThreshold),
                    FraudRuleResult.RiskLevel.MEDIUM
            );
        }

        // Behavioral anomaly — amount is much higher than account's average
        if (context.hasAccountProfile()) {
            AccountProfile profile = context.getAccountProfile();
            BigDecimal avgAmount = profile.getAverageTransactionAmount();

            if (avgAmount.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal threshold = avgAmount.multiply(ANOMALY_MULTIPLIER);
                if (amount.compareTo(threshold) > 0) {
                    BigDecimal multiple = amount.divide(avgAmount, 1, RoundingMode.HALF_UP);
                    return FraudRuleResult.trigger(
                            getName(),
                            30,
                            String.format("Amount $%.2f is %.1fx the account average of $%.2f",
                                    amount, multiple, avgAmount),
                            FraudRuleResult.RiskLevel.HIGH
                    );
                }
            }
        }

        return FraudRuleResult.pass(getName());
    }
}
