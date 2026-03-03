package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.Transaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

/**
 * Duplicate Transaction Rule: detects suspiciously similar transactions
 * processed within a short window — indicative of double-charging or replay attacks.
 */
@Component
public class DuplicateTransactionRule implements FraudRule {

    private static final int DUPLICATE_WINDOW_MINUTES = 5;
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");

    @Override
    public String getName() {
        return "DUPLICATE_TRANSACTION";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        Transaction current = context.getTransaction();
        List<Transaction> recent = context.getRecentTransactions();

        for (Transaction previous : recent) {
            if (previous.getId() != null && previous.getId().equals(current.getId())) {
                continue; // skip self
            }

            boolean sameMerchant = current.getMerchantId().equals(previous.getMerchantId());
            boolean sameAmount = current.getAmount().subtract(previous.getAmount()).abs()
                    .compareTo(AMOUNT_TOLERANCE) <= 0;
            boolean sameChannel = current.getChannel() == previous.getChannel();

            Duration timeDiff = Duration.between(previous.getTimestamp(), current.getTimestamp()).abs();
            boolean withinWindow = timeDiff.toMinutes() <= DUPLICATE_WINDOW_MINUTES;

            if (sameMerchant && sameAmount && withinWindow) {
                return FraudRuleResult.trigger(
                        getName(),
                        35,
                        String.format("Possible duplicate: $%.2f at merchant %s within %d minutes",
                                current.getAmount(), current.getMerchantName(), timeDiff.toMinutes()),
                        sameChannel ? FraudRuleResult.RiskLevel.HIGH : FraudRuleResult.RiskLevel.MEDIUM
                );
            }
        }

        return FraudRuleResult.pass(getName());
    }
}
