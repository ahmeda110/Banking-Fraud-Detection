package com.frauddetection.model;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Represents a fraud alert generated when a suspicious transaction is detected.
 * Alerts are created for REVIEW and BLOCK decisions and managed by analysts.
 */
@Entity
@Table(name = "fraud_alerts", indexes = {
        @Index(name = "idx_alert_transaction", columnList = "transactionId"),
        @Index(name = "idx_alert_account", columnList = "accountId"),
        @Index(name = "idx_alert_status", columnList = "alertStatus"),
        @Index(name = "idx_alert_severity", columnList = "severity")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String transactionId;

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false)
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AlertStatus alertStatus = AlertStatus.OPEN;

    @Column(nullable = false, length = 2000)
    private String triggeredRules;

    @Column(nullable = false, length = 500)
    private String summary;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime resolvedAt;

    private String resolvedBy;

    @Column(length = 1000)
    private String resolutionNotes;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
