package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.AccountProfile;
import org.springframework.stereotype.Component;

/**
 * Account History Rule: evaluates the account's fraud history and risk profile.
 *
 * <p>Accounts with prior fraud alerts or that have been manually flagged
 * as high-risk receive elevated base scores on all transactions.
 */
@Component
public class AccountHistoryRule implements FraudRule {

    @Override
    public String getName() {
        return "ACCOUNT_HISTORY";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        if (!context.hasAccountProfile()) {
            // Brand-new account with no history — moderate caution
            return FraudRuleResult.trigger(
                    getName(),
                    10,
                    "No account history found — new or unrecognized account",
                    FraudRuleResult.RiskLevel.LOW
            );
        }

        AccountProfile profile = context.getAccountProfile();

        if (profile.getIsHighRiskAccount()) {
            return FraudRuleResult.trigger(
                    getName(),
                    40,
                    String.format("Account is manually flagged as high-risk (prior alerts: %d, blocked: %d)",
                            profile.getFraudAlertCount(), profile.getBlockedTransactionCount()),
                    FraudRuleResult.RiskLevel.HIGH
            );
        }

        if (profile.getFraudAlertCount() > 5) {
            return FraudRuleResult.trigger(
                    getName(),
                    25,
                    String.format("Account has %d prior fraud alerts", profile.getFraudAlertCount()),
                    FraudRuleResult.RiskLevel.MEDIUM
            );
        }

        if (profile.getFraudAlertCount() > 0) {
            return FraudRuleResult.trigger(
                    getName(),
                    15,
                    String.format("Account has %d prior fraud alert(s)", profile.getFraudAlertCount()),
                    FraudRuleResult.RiskLevel.LOW
            );
        }

        return FraudRuleResult.pass(getName());
    }
}
