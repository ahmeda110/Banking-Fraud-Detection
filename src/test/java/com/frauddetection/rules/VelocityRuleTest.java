package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("VelocityRule Tests")
class VelocityRuleTest {

    private VelocityRule rule;

    @BeforeEach
    void setUp() {
        rule = new VelocityRule();
        ReflectionTestUtils.setField(rule, "maxTransactionsPerHour", 10);
        ReflectionTestUtils.setField(rule, "maxAmountPerHour", new BigDecimal("5000.00"));
    }

    private FraudAnalysisContext buildContext(long countLastHour, BigDecimal amountLastHour) {
        Transaction transaction = Transaction.builder()
                .id("TXN-001")
                .accountId("ACC-001")
                .merchantId("MERCH-001")
                .merchantName("Test Merchant")
                .amount(new BigDecimal("100.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.ONLINE)
                .timestamp(LocalDateTime.now())
                .build();

        return FraudAnalysisContext.builder()
                .transaction(transaction)
                .transactionCountLastHour(countLastHour)
                .totalAmountLastHour(amountLastHour)
                .transactionCountLast24Hours(0)
                .totalAmountLast24Hours(BigDecimal.ZERO)
                .recentTransactions(Collections.emptyList())
                .build();
    }

    @Test
    @DisplayName("Should PASS when transaction count is within limit")
    void shouldPassWhenCountWithinLimit() {
        FraudRuleResult result = rule.evaluate(buildContext(5, new BigDecimal("500.00")));

        assertThat(result.isTriggered()).isFalse();
        assertThat(result.getScoreContribution()).isZero();
    }

    @Test
    @DisplayName("Should TRIGGER when transaction count exceeds limit")
    void shouldTriggerWhenCountExceedsLimit() {
        FraudRuleResult result = rule.evaluate(buildContext(11, new BigDecimal("1000.00")));

        assertThat(result.isTriggered()).isTrue();
        assertThat(result.getScoreContribution()).isGreaterThan(0);
        assertThat(result.getReason()).contains("transactions in last hour");
    }

    @Test
    @DisplayName("Should TRIGGER with CRITICAL severity when count is double the limit")
    void shouldTriggerCriticalWhenCountIsDoubleLimit() {
        FraudRuleResult result = rule.evaluate(buildContext(22, new BigDecimal("2000.00")));

        assertThat(result.isTriggered()).isTrue();
        assertThat(result.getRiskLevel()).isEqualTo(FraudRuleResult.RiskLevel.CRITICAL);
        assertThat(result.getScoreContribution()).isGreaterThanOrEqualTo(40);
    }

    @Test
    @DisplayName("Should TRIGGER when amount velocity exceeds limit")
    void shouldTriggerWhenAmountExceedsLimit() {
        FraudRuleResult result = rule.evaluate(buildContext(3, new BigDecimal("6000.00")));

        assertThat(result.isTriggered()).isTrue();
        assertThat(result.getScoreContribution()).isEqualTo(35);
        assertThat(result.getReason()).contains("Total amount");
    }

    @Test
    @DisplayName("Should have correct rule name")
    void shouldHaveCorrectRuleName() {
        assertThat(rule.getName()).isEqualTo("VELOCITY_CHECK");
    }
}
