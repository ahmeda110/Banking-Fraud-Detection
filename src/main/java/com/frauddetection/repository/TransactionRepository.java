package com.frauddetection.repository;

import com.frauddetection.model.Transaction;
import com.frauddetection.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, String> {

    List<Transaction> findByAccountIdOrderByTimestampDesc(String accountId);

    List<Transaction> findByAccountIdAndTimestampBetween(
            String accountId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.accountId = :accountId AND t.timestamp >= :since")
    long countRecentTransactions(@Param("accountId") String accountId,
                                 @Param("since") LocalDateTime since);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.accountId = :accountId AND t.timestamp >= :since")
    BigDecimal sumRecentTransactionAmounts(@Param("accountId") String accountId,
                                           @Param("since") LocalDateTime since);

    @Query("SELECT t FROM Transaction t WHERE t.accountId = :accountId AND t.timestamp >= :since ORDER BY t.timestamp DESC")
    List<Transaction> findRecentTransactions(@Param("accountId") String accountId,
                                              @Param("since") LocalDateTime since);

    List<Transaction> findByStatus(TransactionStatus status);

    @Query("SELECT t FROM Transaction t ORDER BY t.timestamp DESC")
    List<Transaction> findAllOrderByTimestampDesc(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.status = :status")
    long countByStatus(@Param("status") TransactionStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.timestamp >= :since AND t.status != 'BLOCKED'")
    BigDecimal sumApprovedAmountSince(@Param("since") LocalDateTime since);

    @Query("SELECT t FROM Transaction t WHERE t.merchantId = :merchantId AND t.timestamp >= :since")
    List<Transaction> findByMerchantIdSince(@Param("merchantId") String merchantId,
                                             @Param("since") LocalDateTime since);
}
