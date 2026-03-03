package com.frauddetection.service;

import com.frauddetection.engine.FraudAnalysisResult;
import com.frauddetection.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the full fraud detection pipeline.
 * Uses an in-memory H2 database — no external dependencies.
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("FraudDetectionService Integration Tests")
class FraudDetectionServiceIntegrationTest {

    @Autowired
    private FraudDetectionService fraudDetectionService;

    private Transaction buildTransaction(String accountId, BigDecimal amount,
                                          TransactionChannel channel, LocalDateTime time) {
        return Transaction.builder()
                .accountId(accountId)
                .merchantId("MERCH-TEST")
                .merchantName("Test Merchant")
                .amount(amount)
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(channel)
                .countryCode("US")
                .city("New York")
                .latitude(40.7128)
                .longitude(-74.0060)
                .timestamp(time)
                .build();
    }

    @Test
    @DisplayName("Normal transaction should be APPROVED")
    void normalTransactionShouldBeApproved() {
        Transaction transaction = buildTransaction(
                "TEST-ACC-NORMAL",
                new BigDecimal("45.99"),
                TransactionChannel.IN_STORE,
                LocalDateTime.now()
        );

        FraudAnalysisResult result = fraudDetectionService.processTransaction(transaction);

        assertThat(result.getDecision()).isEqualTo(FraudDecision.APPROVE);
        assertThat(result.getTotalRiskScore()).isLessThan(50);
    }

    @Test
    @DisplayName("Very large transaction should trigger HIGH_AMOUNT rule")
    void veryLargeTransactionShouldTriggerHighAmountRule() {
        Transaction transaction = buildTransaction(
                "TEST-ACC-LARGE",
                new BigDecimal("55000.00"),
                TransactionChannel.ONLINE,
                LocalDateTime.now()
        );

        FraudAnalysisResult result = fraudDetectionService.processTransaction(transaction);

        assertThat(result.getDecision()).isIn(FraudDecision.REVIEW, FraudDecision.BLOCK);
        assertThat(result.getTriggeredRules()).anyMatch(r -> r.getRuleName().equals("HIGH_AMOUNT"));
    }

    @Test
    @DisplayName("Transaction should be persisted with decision after processing")
    void transactionShouldBePersistedWithDecision() {
        Transaction transaction = buildTransaction(
                "TEST-ACC-PERSIST",
                new BigDecimal("25.00"),
                TransactionChannel.MOBILE,
                LocalDateTime.now()
        );

        FraudAnalysisResult result = fraudDetectionService.processTransaction(transaction);

        // Verify transaction was persisted with decision
        Transaction persisted = fraudDetectionService.getTransaction(result.getTransactionId())
                .orElseThrow();

        assertThat(persisted.getFraudDecision()).isNotNull();
        assertThat(persisted.getRiskScore()).isNotNull();
        assertThat(persisted.getStatus()).isNotEqualTo(TransactionStatus.PENDING);
        assertThat(persisted.getProcessedAt()).isNotNull();
    }

    @Test
    @DisplayName("Card testing pattern should be detected")
    void cardTestingPatternShouldBeDetected() {
        String accountId = "TEST-ACC-CARDTEST-" + System.currentTimeMillis();
        LocalDateTime base = LocalDateTime.now();

        // Submit 4 micro transactions
        for (int i = 0; i < 4; i++) {
            Transaction microTxn = buildTransaction(accountId, new BigDecimal("1.00"),
                    TransactionChannel.ONLINE, base.minusMinutes(30 - i));
            fraudDetectionService.processTransaction(microTxn);
        }

        // The last one should trigger the card testing rule
        FraudAnalysisResult lastResult = fraudDetectionService.processTransaction(
                buildTransaction(accountId, new BigDecimal("1.00"),
                        TransactionChannel.ONLINE, base));

        assertThat(lastResult.getTriggeredRules())
                .anyMatch(r -> r.getRuleName().equals("CARD_TESTING"));
    }

    @Test
    @DisplayName("Fraud alert should be created for blocked transaction")
    void fraudAlertShouldBeCreatedForBlockedTransaction() {
        Transaction highRiskTransaction = buildTransaction(
                "TEST-ACC-ALERT",
                new BigDecimal("60000.00"),
                TransactionChannel.WIRE,
                LocalDateTime.now()
        );

        fraudDetectionService.processTransaction(highRiskTransaction);

        // Active alerts should contain at least one entry
        assertThat(fraudDetectionService.getActiveAlerts()).isNotEmpty();
    }

    @Test
    @DisplayName("Processing time should be under 500ms")
    void processingTimeShouldBeUnder500ms() {
        Transaction transaction = buildTransaction(
                "TEST-ACC-PERF",
                new BigDecimal("100.00"),
                TransactionChannel.ONLINE,
                LocalDateTime.now()
        );

        FraudAnalysisResult result = fraudDetectionService.processTransaction(transaction);

        assertThat(result.getProcessingTimeMs()).isLessThan(500);
    }
}
