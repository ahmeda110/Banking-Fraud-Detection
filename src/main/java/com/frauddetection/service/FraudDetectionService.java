package com.frauddetection.service;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudAnalysisResult;
import com.frauddetection.engine.FraudDetectionEngine;
import com.frauddetection.model.*;
import com.frauddetection.repository.AccountProfileRepository;
import com.frauddetection.repository.FraudAlertRepository;
import com.frauddetection.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Core service that drives the end-to-end fraud detection pipeline:
 * <ol>
 *   <li>Persist the incoming transaction</li>
 *   <li>Build the analysis context (fetch velocity data, account profile, history)</li>
 *   <li>Invoke the fraud detection engine</li>
 *   <li>Update the transaction with the decision</li>
 *   <li>Create fraud alerts for REVIEW/BLOCK decisions</li>
 *   <li>Update the account behavioral profile</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private final FraudDetectionEngine engine;
    private final TransactionRepository transactionRepository;
    private final FraudAlertRepository alertRepository;
    private final AccountProfileRepository profileRepository;

    /**
     * Main entry point: accepts a transaction, runs full fraud analysis, and returns the result.
     */
    @Transactional
    public FraudAnalysisResult processTransaction(Transaction transaction) {
        log.info("Processing transaction for account: {} | Amount: {} {}",
                transaction.getAccountId(), transaction.getAmount(), transaction.getCurrency());

        // 1. Persist transaction as PENDING
        transaction = transactionRepository.save(transaction);

        // 2. Build analysis context with all required data
        FraudAnalysisContext context = buildAnalysisContext(transaction);

        // 3. Run the engine
        FraudAnalysisResult result = engine.analyze(context);

        // 4. Apply decision to the transaction
        applyDecision(transaction, result);

        // 5. Create alert if warranted
        if (result.requiresReview() || result.isFraudulent()) {
            createAlert(transaction, result);
        }

        // 6. Update or create account profile
        updateAccountProfile(transaction, result);

        log.info("Transaction {} processed: score={}, decision={}",
                transaction.getId(), result.getTotalRiskScore(), result.getDecision());

        return result;
    }

    private FraudAnalysisContext buildAnalysisContext(Transaction transaction) {
        String accountId = transaction.getAccountId();
        LocalDateTime now = transaction.getTimestamp();

        // Velocity data — last hour
        LocalDateTime oneHourAgo = now.minusHours(1);
        long countLastHour = transactionRepository.countRecentTransactions(accountId, oneHourAgo);
        BigDecimal amountLastHour = transactionRepository.sumRecentTransactionAmounts(accountId, oneHourAgo);

        // Velocity data — last 24 hours
        LocalDateTime oneDayAgo = now.minusHours(24);
        long countLast24h = transactionRepository.countRecentTransactions(accountId, oneDayAgo);
        BigDecimal amountLast24h = transactionRepository.sumRecentTransactionAmounts(accountId, oneDayAgo);

        // Recent transactions list for duplicate/pattern checks
        List<Transaction> recent = transactionRepository.findRecentTransactions(accountId, oneHourAgo);

        // Previous transaction for geo comparison
        List<Transaction> history = transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
        Transaction previousTransaction = history.stream()
                .filter(t -> !t.getId().equals(transaction.getId()))
                .findFirst()
                .orElse(null);

        // Account profile
        AccountProfile profile = profileRepository.findById(accountId).orElse(null);

        return FraudAnalysisContext.builder()
                .transaction(transaction)
                .accountProfile(profile)
                .transactionCountLastHour(countLastHour)
                .totalAmountLastHour(amountLastHour)
                .transactionCountLast24Hours(countLast24h)
                .totalAmountLast24Hours(amountLast24h)
                .recentTransactions(recent)
                .previousTransaction(previousTransaction)
                .build();
    }

    private void applyDecision(Transaction transaction, FraudAnalysisResult result) {
        transaction.setRiskScore(result.getTotalRiskScore());
        transaction.setFraudDecision(result.getDecision());
        transaction.setFraudReasons(result.buildReasonSummary());
        transaction.setProcessedAt(LocalDateTime.now());

        transaction.setStatus(switch (result.getDecision()) {
            case APPROVE -> TransactionStatus.APPROVED;
            case REVIEW  -> TransactionStatus.UNDER_REVIEW;
            case BLOCK   -> TransactionStatus.BLOCKED;
        });

        transactionRepository.save(transaction);
    }

    private void createAlert(Transaction transaction, FraudAnalysisResult result) {
        AlertSeverity severity = determineSeverity(result.getTotalRiskScore());

        FraudAlert alert = FraudAlert.builder()
                .transactionId(transaction.getId())
                .accountId(transaction.getAccountId())
                .riskScore(result.getTotalRiskScore())
                .severity(severity)
                .alertStatus(AlertStatus.OPEN)
                .triggeredRules(result.buildTriggeredRuleNames())
                .summary(buildAlertSummary(transaction, result))
                .createdAt(LocalDateTime.now())
                .build();

        alertRepository.save(alert);
        log.warn("Fraud alert created: txn={} severity={} score={}",
                transaction.getId(), severity, result.getTotalRiskScore());
    }

    private AlertSeverity determineSeverity(int score) {
        if (score >= 90) return AlertSeverity.CRITICAL;
        if (score >= 70) return AlertSeverity.HIGH;
        if (score >= 50) return AlertSeverity.MEDIUM;
        return AlertSeverity.LOW;
    }

    private String buildAlertSummary(Transaction transaction, FraudAnalysisResult result) {
        return String.format("[%s] $%.2f %s at %s | Score: %d | Rules: %s",
                result.getDecision(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getMerchantName(),
                result.getTotalRiskScore(),
                result.buildTriggeredRuleNames());
    }

    private void updateAccountProfile(Transaction transaction, FraudAnalysisResult result) {
        String accountId = transaction.getAccountId();
        AccountProfile profile = profileRepository.findById(accountId)
                .orElse(AccountProfile.builder()
                        .accountId(accountId)
                        .createdAt(LocalDateTime.now())
                        .build());

        // Update running stats
        int totalCount = profile.getTotalTransactionCount() + 1;
        BigDecimal currentAvg = profile.getAverageTransactionAmount();
        BigDecimal newAvg = currentAvg.multiply(BigDecimal.valueOf(totalCount - 1))
                .add(transaction.getAmount())
                .divide(BigDecimal.valueOf(totalCount), 4, RoundingMode.HALF_UP);

        profile.setTotalTransactionCount(totalCount);
        profile.setAverageTransactionAmount(newAvg);
        profile.setLastTransactionTime(transaction.getTimestamp());
        profile.setLastKnownCountry(transaction.getCountryCode());
        profile.setLastKnownCity(transaction.getCity());
        profile.setLastKnownLatitude(transaction.getLatitude());
        profile.setLastKnownLongitude(transaction.getLongitude());

        // Track fraud metrics
        if (result.requiresReview() || result.isFraudulent()) {
            profile.setFraudAlertCount(profile.getFraudAlertCount() + 1);
        }
        if (result.isFraudulent()) {
            profile.setBlockedTransactionCount(profile.getBlockedTransactionCount() + 1);
        }
        // Auto-flag account as high risk after repeated fraud
        if (profile.getFraudAlertCount() >= 3) {
            profile.setIsHighRiskAccount(true);
        }

        profileRepository.save(profile);
    }

    // -------------------------------------------------------------------------
    // Query methods
    // -------------------------------------------------------------------------

    public Optional<Transaction> getTransaction(String id) {
        return transactionRepository.findById(id);
    }

    public List<Transaction> getTransactionsByAccount(String accountId) {
        return transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
    }

    public List<FraudAlert> getActiveAlerts() {
        return alertRepository.findActiveAlerts();
    }

    public Optional<FraudAlert> getAlert(String alertId) {
        return alertRepository.findById(alertId);
    }

    @Transactional
    public FraudAlert resolveAlert(String alertId, String resolvedBy,
                                   AlertStatus resolution, String notes) {
        FraudAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + alertId));

        alert.setAlertStatus(resolution);
        alert.setResolvedBy(resolvedBy);
        alert.setResolvedAt(LocalDateTime.now());
        alert.setResolutionNotes(notes);

        return alertRepository.save(alert);
    }
}
