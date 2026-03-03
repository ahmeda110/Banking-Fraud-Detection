package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Velocity Rule: detects abnormally high transaction frequency or volume
 * within a rolling time window — a classic card-testing and fraud indicator.
 */
@Component
public class VelocityRule implements FraudRule {

    @Value("${fraud.engine.velocity.max.transactions:10}")
    private int maxTransactionsPerHour;

    @Value("${fraud.engine.velocity.max.amount:5000.00}")
    private BigDecimal maxAmountPerHour;

    @Override
    public String getName() {
        return "VELOCITY_CHECK";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        long count = context.getTransactionCountLastHour();
        BigDecimal totalAmount = context.getTotalAmountLastHour();

        // Transaction count breach — possible card testing or bot activity
        if (count >= maxTransactionsPerHour) {
            int score = calculateCountScore(count);
            return FraudRuleResult.trigger(
                    getName(),
                    score,
                    String.format("%d transactions in last hour (limit: %d)", count, maxTransactionsPerHour),
                    count >= maxTransactionsPerHour * 2 ? FraudRuleResult.RiskLevel.CRITICAL : FraudRuleResult.RiskLevel.HIGH
            );
        }

        // Amount velocity breach — possible large-scale fraud
        if (totalAmount.compareTo(maxAmountPerHour) > 0) {
            return FraudRuleResult.trigger(
                    getName(),
                    35,
                    String.format("Total amount $%.2f in last hour exceeds limit of $%.2f",
                            totalAmount, maxAmountPerHour),
                    FraudRuleResult.RiskLevel.HIGH
            );
        }

        return FraudRuleResult.pass(getName());
    }

    private int calculateCountScore(long count) {
        // Escalating score based on how far over the limit
        double ratio = (double) count / maxTransactionsPerHour;
        if (ratio >= 3.0) return 50;
        if (ratio >= 2.0) return 40;
        return 25;
    }
}
