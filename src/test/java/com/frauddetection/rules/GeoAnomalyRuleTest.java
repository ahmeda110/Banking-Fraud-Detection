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

@DisplayName("GeoAnomalyRule Tests")
class GeoAnomalyRuleTest {

    private GeoAnomalyRule rule;

    @BeforeEach
    void setUp() {
        rule = new GeoAnomalyRule();
        ReflectionTestUtils.setField(rule, "suspiciousDistanceKm", 500.0);
    }

    private Transaction buildTransaction(String city, double lat, double lon,
                                          String country, LocalDateTime time) {
        return Transaction.builder()
                .id("TXN-" + city)
                .accountId("ACC-001")
                .merchantId("MERCH-001")
                .merchantName("Test")
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.IN_STORE)
                .countryCode(country)
                .city(city)
                .latitude(lat)
                .longitude(lon)
                .timestamp(time)
                .build();
    }

    @Test
    @DisplayName("Should PASS for same city transaction")
    void shouldPassForSameCityTransaction() {
        Transaction current = buildTransaction("New York", 40.7128, -74.0060, "US", LocalDateTime.now());
        Transaction previous = buildTransaction("New York", 40.7128, -74.0060, "US", LocalDateTime.now().minusHours(2));

        FraudAnalysisContext context = FraudAnalysisContext.builder()
                .transaction(current)
                .previousTransaction(previous)
                .transactionCountLastHour(1)
                .totalAmountLastHour(new BigDecimal("50"))
                .transactionCountLast24Hours(1)
                .totalAmountLast24Hours(new BigDecimal("50"))
                .recentTransactions(Collections.emptyList())
                .build();

        FraudRuleResult result = rule.evaluate(context);
        assertThat(result.isTriggered()).isFalse();
    }

    @Test
    @DisplayName("Should TRIGGER for impossible travel — New York to London in 30 minutes")
    void shouldTriggerForImpossibleTravel() {
        LocalDateTime now = LocalDateTime.now();
        Transaction current  = buildTransaction("London",   51.5074, -0.1278, "GB", now);
        Transaction previous = buildTransaction("New York", 40.7128, -74.0060, "US", now.minusMinutes(30));

        FraudAnalysisContext context = FraudAnalysisContext.builder()
                .transaction(current)
                .previousTransaction(previous)
                .transactionCountLastHour(1)
                .totalAmountLastHour(new BigDecimal("50"))
                .transactionCountLast24Hours(1)
                .totalAmountLast24Hours(new BigDecimal("50"))
                .recentTransactions(Collections.emptyList())
                .build();

        FraudRuleResult result = rule.evaluate(context);
        assertThat(result.isTriggered()).isTrue();
        assertThat(result.getRiskLevel()).isEqualTo(FraudRuleResult.RiskLevel.CRITICAL);
        assertThat(result.getScoreContribution()).isEqualTo(50);
        assertThat(result.getReason()).contains("Impossible travel");
    }

    @Test
    @DisplayName("Should TRIGGER for rapid country change with no geo coordinates")
    void shouldTriggerForRapidCountryChange() {
        LocalDateTime now = LocalDateTime.now();
        Transaction current = Transaction.builder()
                .id("TXN-002")
                .accountId("ACC-001")
                .merchantId("MERCH-002")
                .merchantName("Test")
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.ONLINE)
                .countryCode("DE")
                .timestamp(now)
                .build();

        Transaction previous = Transaction.builder()
                .id("TXN-001")
                .accountId("ACC-001")
                .merchantId("MERCH-001")
                .merchantName("Test")
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.ONLINE)
                .countryCode("US")
                .timestamp(now.minusMinutes(45))
                .build();

        FraudAnalysisContext context = FraudAnalysisContext.builder()
                .transaction(current)
                .previousTransaction(previous)
                .transactionCountLastHour(1)
                .totalAmountLastHour(new BigDecimal("50"))
                .transactionCountLast24Hours(1)
                .totalAmountLast24Hours(new BigDecimal("50"))
                .recentTransactions(Collections.emptyList())
                .build();

        FraudRuleResult result = rule.evaluate(context);
        assertThat(result.isTriggered()).isTrue();
        assertThat(result.getReason()).contains("Country change");
    }
}
