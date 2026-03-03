package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.TransactionChannel;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

/**
 * Time Pattern Rule: detects transactions occurring at suspicious hours.
 *
 * <p>Online and wire transactions between 1AM–5AM are statistically
 * over-represented in fraudulent activity patterns.
 */
@Component
public class TimePatternRule implements FraudRule {

    private static final LocalTime SUSPICIOUS_START = LocalTime.of(1, 0);
    private static final LocalTime SUSPICIOUS_END   = LocalTime.of(5, 0);

    @Override
    public String getName() {
        return "TIME_PATTERN";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        LocalTime txTime = context.getTransaction().getTimestamp().toLocalTime();
        TransactionChannel channel = context.getTransaction().getChannel();

        boolean isSuspiciousHour = !txTime.isBefore(SUSPICIOUS_START) && txTime.isBefore(SUSPICIOUS_END);

        if (isSuspiciousHour) {
            // Online/wire transactions at night are highest risk
            if (channel == TransactionChannel.ONLINE || channel == TransactionChannel.WIRE) {
                return FraudRuleResult.trigger(
                        getName(),
                        20,
                        String.format("%s transaction at suspicious hour: %s", channel, txTime),
                        FraudRuleResult.RiskLevel.MEDIUM
                );
            }
            // ATM/mobile at night — lower risk but still worth noting
            if (channel == TransactionChannel.ATM || channel == TransactionChannel.MOBILE) {
                return FraudRuleResult.trigger(
                        getName(),
                        10,
                        String.format("%s transaction at unusual hour: %s", channel, txTime),
                        FraudRuleResult.RiskLevel.LOW
                );
            }
        }

        return FraudRuleResult.pass(getName());
    }
}
