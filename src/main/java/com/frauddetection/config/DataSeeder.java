package com.frauddetection.config;

import com.frauddetection.model.*;
import com.frauddetection.service.FraudDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Seeds the application with realistic demo transactions on startup.
 * Active by default (not test profile) so the API is immediately explorable.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final FraudDetectionService fraudDetectionService;

    @Override
    public void run(String... args) {
        log.info("Seeding demo transactions...");

        // 1. Normal everyday purchase — should APPROVE
        processTransaction(Transaction.builder()
                .accountId("ACC-001")
                .merchantId("MERCH-STARBUCKS")
                .merchantName("Starbucks Coffee")
                .amount(new BigDecimal("6.50"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.IN_STORE)
                .countryCode("US")
                .city("New York")
                .latitude(40.7128)
                .longitude(-74.0060)
                .timestamp(LocalDateTime.now().minusHours(3))
                .build());

        // 2. Normal online purchase — should APPROVE
        processTransaction(Transaction.builder()
                .accountId("ACC-002")
                .merchantId("MERCH-AMAZON")
                .merchantName("Amazon")
                .amount(new BigDecimal("89.99"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.ONLINE)
                .countryCode("US")
                .city("Seattle")
                .timestamp(LocalDateTime.now().minusHours(2))
                .build());

        // 3. Suspicious large amount — should trigger HIGH_AMOUNT
        processTransaction(Transaction.builder()
                .accountId("ACC-003")
                .merchantId("MERCH-JEWELRY")
                .merchantName("Luxury Jewelers International")
                .amount(new BigDecimal("15000.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.IN_STORE)
                .countryCode("US")
                .city("Las Vegas")
                .latitude(36.1699)
                .longitude(-115.1398)
                .timestamp(LocalDateTime.now().minusHours(1))
                .build());

        // 4. Geo anomaly scenario — first transaction in NY
        processTransaction(Transaction.builder()
                .accountId("ACC-004")
                .merchantId("MERCH-DELI")
                .merchantName("Manhattan Deli")
                .amount(new BigDecimal("14.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.IN_STORE)
                .countryCode("US")
                .city("New York")
                .latitude(40.7128)
                .longitude(-74.0060)
                .timestamp(LocalDateTime.now().minusMinutes(30))
                .build());

        // 5. Geo anomaly — same account, now in London 30 min later (IMPOSSIBLE TRAVEL!)
        processTransaction(Transaction.builder()
                .accountId("ACC-004")
                .merchantId("MERCH-LONDON-SHOP")
                .merchantName("Oxford Street Store")
                .amount(new BigDecimal("250.00"))
                .currency("USD")
                .type(TransactionType.PURCHASE)
                .channel(TransactionChannel.IN_STORE)
                .countryCode("GB")
                .city("London")
                .latitude(51.5074)
                .longitude(-0.1278)
                .timestamp(LocalDateTime.now().minusMinutes(10))
                .build());

        // 6. Card testing pattern — multiple micro transactions
        String cardTestAccount = "ACC-005";
        for (int i = 0; i < 4; i++) {
            processTransaction(Transaction.builder()
                    .accountId(cardTestAccount)
                    .merchantId("MERCH-GAS-" + i)
                    .merchantName("Gas Station " + i)
                    .amount(new BigDecimal("1.00"))
                    .currency("USD")
                    .type(TransactionType.PURCHASE)
                    .channel(TransactionChannel.ONLINE)
                    .countryCode("US")
                    .city("Chicago")
                    .timestamp(LocalDateTime.now().minusMinutes(45 - (i * 5)))
                    .build());
        }

        // 7. Very high-risk transaction — large wire at 3AM
        processTransaction(Transaction.builder()
                .accountId("ACC-006")
                .merchantId("MERCH-WIRE")
                .merchantName("International Wire Transfer")
                .amount(new BigDecimal("48000.00"))
                .currency("USD")
                .type(TransactionType.TRANSFER)
                .channel(TransactionChannel.WIRE)
                .countryCode("US")
                .city("Miami")
                .timestamp(LocalDateTime.now().withHour(3).withMinute(15))
                .build());

        log.info("Demo data seeded successfully. Explore the API at http://localhost:8080/swagger-ui.html");
        log.info("H2 Console available at: http://localhost:8080/h2-console");
    }

    private void processTransaction(Transaction transaction) {
        try {
            var result = fraudDetectionService.processTransaction(transaction);
            log.info("  [{}] {} | ${} | Score: {} | {}",
                    result.getDecision(),
                    transaction.getMerchantName(),
                    transaction.getAmount(),
                    result.getTotalRiskScore(),
                    result.buildTriggeredRuleNames().isEmpty() ? "Clean" : result.buildTriggeredRuleNames()
            );
        } catch (Exception e) {
            log.error("Failed to seed transaction: {}", e.getMessage());
        }
    }
}
