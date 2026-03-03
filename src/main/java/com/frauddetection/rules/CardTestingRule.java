package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.Transaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Card Testing Rule: detects the pattern where fraudsters make multiple
 * small "probe" transactions to verify a stolen card is active,
 * typically followed by a large fraudulent purchase.
 *
 * <p>Signature: 3+ transactions under $5 from the same account in the last hour.
 */
@Component
public class CardTestingRule implements FraudRule {

    private static final BigDecimal MICRO_AMOUNT_THRESHOLD = new BigDecimal("5.00");
    private static final int MICRO_TRANSACTION_TRIGGER_COUNT = 3;

    @Override
    public String getName() {
        return "CARD_TESTING";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        List<Transaction> recentTransactions = context.getRecentTransactions();

        long microTransactionCount = recentTransactions.stream()
                .filter(t -> t.getAmount().compareTo(MICRO_AMOUNT_THRESHOLD) < 0)
                .count();

        // Count the current transaction too
        boolean currentIsMicro = context.getTransaction().getAmount()
                .compareTo(MICRO_AMOUNT_THRESHOLD) < 0;
        if (currentIsMicro) {
            microTransactionCount++;
        }

        if (microTransactionCount >= MICRO_TRANSACTION_TRIGGER_COUNT) {
            return FraudRuleResult.trigger(
                    getName(),
                    40,
                    String.format("Card testing pattern detected: %d micro-transactions (< $%.2f) in last hour",
                            microTransactionCount, MICRO_AMOUNT_THRESHOLD),
                    FraudRuleResult.RiskLevel.HIGH
            );
        }

        return FraudRuleResult.pass(getName());
    }
}
