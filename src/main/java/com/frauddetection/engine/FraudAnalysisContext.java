package com.frauddetection.engine;

import com.frauddetection.model.AccountProfile;
import com.frauddetection.model.Transaction;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Encapsulates all data required for fraud rule evaluation.
 * Built once per transaction and passed to all rules, avoiding repeated DB queries.
 */
@Data
@Builder
public class FraudAnalysisContext {

    private final Transaction transaction;
    private final AccountProfile accountProfile;

    // Velocity data (pre-fetched from DB)
    private final long transactionCountLastHour;
    private final BigDecimal totalAmountLastHour;
    private final long transactionCountLast24Hours;
    private final BigDecimal totalAmountLast24Hours;
    private final List<Transaction> recentTransactions;

    // Previous transaction for location comparison
    private final Transaction previousTransaction;

    public boolean hasAccountProfile() {
        return accountProfile != null;
    }

    public boolean hasPreviousTransaction() {
        return previousTransaction != null;
    }
}
