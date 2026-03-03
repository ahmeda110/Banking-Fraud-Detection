package com.frauddetection.model;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Maintains a behavioral profile for each account used in anomaly detection.
 * Updated after each processed transaction to reflect the account's latest patterns.
 */
@Entity
@Table(name = "account_profiles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountProfile {

    @Id
    private String accountId;

    // Spending behavior baselines
    @Column(precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal averageTransactionAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal totalSpendLast30Days = BigDecimal.ZERO;

    @Builder.Default
    private Integer transactionCountLast30Days = 0;

    @Builder.Default
    private Integer totalTransactionCount = 0;

    // Location tracking
    private String lastKnownCountry;
    private String lastKnownCity;
    private Double lastKnownLatitude;
    private Double lastKnownLongitude;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastTransactionTime;

    // Risk indicators
    @Builder.Default
    private Integer fraudAlertCount = 0;

    @Builder.Default
    private Integer blockedTransactionCount = 0;

    @Builder.Default
    private Boolean isHighRiskAccount = false;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
