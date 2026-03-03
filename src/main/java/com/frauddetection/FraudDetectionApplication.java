package com.frauddetection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Real-Time Fraud Detection Engine
 *
 * <p>Architecture overview:
 * <pre>
 *   REST API Layer          →  TransactionController, AlertController, DashboardController
 *   Service Layer           →  FraudDetectionService, DashboardService
 *   Fraud Engine            →  FraudDetectionEngine (concurrent rule execution)
 *   Rules (Strategy Pattern)→  VelocityRule, HighAmountRule, GeoAnomalyRule,
 *                               TimePatternRule, AccountHistoryRule,
 *                               DuplicateTransactionRule, CardTestingRule
 *   Persistence Layer       →  TransactionRepository, FraudAlertRepository, AccountProfileRepository
 * </pre>
 *
 * <p>Key design patterns used:
 * <ul>
 *   <li><b>Strategy Pattern</b>: each fraud rule is a pluggable strategy implementing {@code FraudRule}</li>
 *   <li><b>Builder Pattern</b>: all domain objects and DTOs use Lombok @Builder</li>
 *   <li><b>Repository Pattern</b>: clean data access abstraction via Spring Data JPA</li>
 *   <li><b>Context Object Pattern</b>: {@code FraudAnalysisContext} encapsulates all rule inputs</li>
 * </ul>
 */
@SpringBootApplication
public class FraudDetectionApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudDetectionApplication.class, args);
    }
}
