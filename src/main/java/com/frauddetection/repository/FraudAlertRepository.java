package com.frauddetection.repository;

import com.frauddetection.model.AlertSeverity;
import com.frauddetection.model.AlertStatus;
import com.frauddetection.model.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, String> {

    Optional<FraudAlert> findByTransactionId(String transactionId);

    List<FraudAlert> findByAccountIdOrderByCreatedAtDesc(String accountId);

    List<FraudAlert> findByAlertStatusOrderByCreatedAtDesc(AlertStatus status);

    List<FraudAlert> findBySeverityOrderByCreatedAtDesc(AlertSeverity severity);

    @Query("SELECT f FROM FraudAlert f WHERE f.alertStatus IN ('OPEN', 'IN_REVIEW') ORDER BY f.severity DESC, f.createdAt DESC")
    List<FraudAlert> findActiveAlerts();

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.alertStatus = :status")
    long countByStatus(@Param("status") AlertStatus status);

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.createdAt >= :since")
    long countAlertsSince(@Param("since") LocalDateTime since);

    @Query("SELECT f FROM FraudAlert f WHERE f.createdAt >= :since ORDER BY f.createdAt DESC")
    List<FraudAlert> findAlertsSince(@Param("since") LocalDateTime since);
}
