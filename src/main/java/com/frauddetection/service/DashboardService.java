package com.frauddetection.service;

import com.frauddetection.model.*;
import com.frauddetection.repository.AccountProfileRepository;
import com.frauddetection.repository.FraudAlertRepository;
import com.frauddetection.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Provides aggregated analytics and KPIs for the operational dashboard.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TransactionRepository transactionRepository;
    private final FraudAlertRepository alertRepository;
    private final AccountProfileRepository profileRepository;

    public DashboardMetrics getDashboardMetrics() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24Hours = now.minusHours(24);
        LocalDateTime lastHour = now.minusHours(1);

        long totalTransactions = transactionRepository.count();
        long approvedCount = transactionRepository.countByStatus(TransactionStatus.APPROVED);
        long blockedCount = transactionRepository.countByStatus(TransactionStatus.BLOCKED);
        long reviewCount = transactionRepository.countByStatus(TransactionStatus.UNDER_REVIEW);

        long openAlerts = alertRepository.countByStatus(AlertStatus.OPEN);
        long alertsLast24h = alertRepository.countAlertsSince(last24Hours);

        BigDecimal approvedVolume = transactionRepository.sumApprovedAmountSince(last24Hours);

        double fraudRate = totalTransactions > 0
                ? (double) blockedCount / totalTransactions * 100
                : 0.0;

        // Alert severity breakdown
        List<FraudAlert> activeAlerts = alertRepository.findActiveAlerts();
        Map<String, Long> severityBreakdown = activeAlerts.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getSeverity().name(),
                        Collectors.counting()
                ));

        // Recent transactions
        List<Transaction> recentTransactions = transactionRepository
                .findAllOrderByTimestampDesc(org.springframework.data.domain.PageRequest.of(0, 10));

        // High risk accounts count
        long highRiskAccounts = profileRepository.findHighRiskAccounts().size();

        return DashboardMetrics.builder()
                .totalTransactions(totalTransactions)
                .approvedTransactions(approvedCount)
                .blockedTransactions(blockedCount)
                .reviewTransactions(reviewCount)
                .fraudRatePercent(BigDecimal.valueOf(fraudRate).setScale(2, RoundingMode.HALF_UP))
                .openAlerts(openAlerts)
                .alertsLast24Hours(alertsLast24h)
                .approvedVolumeLast24Hours(approvedVolume)
                .severityBreakdown(severityBreakdown)
                .recentTransactions(recentTransactions)
                .activeAlerts(activeAlerts)
                .highRiskAccountCount(highRiskAccounts)
                .generatedAt(now)
                .build();
    }

    public Map<String, Object> getAccountSummary(String accountId) {
        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
        List<FraudAlert> alerts = alertRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        AccountProfile profile = profileRepository.findById(accountId).orElse(null);

        Map<String, Object> summary = new HashMap<>();
        summary.put("accountId", accountId);
        summary.put("profile", profile);
        summary.put("totalTransactions", transactions.size());
        summary.put("blockedTransactions", transactions.stream()
                .filter(t -> t.getStatus() == TransactionStatus.BLOCKED).count());
        summary.put("totalAlerts", alerts.size());
        summary.put("recentTransactions", transactions.stream().limit(20).collect(Collectors.toList()));
        summary.put("recentAlerts", alerts.stream().limit(10).collect(Collectors.toList()));

        return summary;
    }
}
