package com.frauddetection.service;

import com.frauddetection.model.FraudAlert;
import com.frauddetection.model.Transaction;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardMetrics {
    private final long totalTransactions;
    private final long approvedTransactions;
    private final long blockedTransactions;
    private final long reviewTransactions;
    private final BigDecimal fraudRatePercent;
    private final long openAlerts;
    private final long alertsLast24Hours;
    private final BigDecimal approvedVolumeLast24Hours;
    private final Map<String, Long> severityBreakdown;
    private final List<Transaction> recentTransactions;
    private final List<FraudAlert> activeAlerts;
    private final long highRiskAccountCount;
    private final LocalDateTime generatedAt;
}
