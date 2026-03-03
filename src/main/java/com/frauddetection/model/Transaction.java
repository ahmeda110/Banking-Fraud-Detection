package com.frauddetection.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Core domain model representing a financial transaction submitted for fraud analysis.
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_account_id", columnList = "accountId"),
        @Index(name = "idx_timestamp", columnList = "timestamp"),
        @Index(name = "idx_status", columnList = "status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @NotBlank(message = "Account ID is required")
    @Column(nullable = false)
    private String accountId;

    @NotBlank(message = "Merchant ID is required")
    @Column(nullable = false)
    private String merchantId;

    @NotBlank(message = "Merchant name is required")
    private String merchantName;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionChannel channel;

    // Geolocation data
    private String countryCode;
    private String city;
    private Double latitude;
    private Double longitude;
    private String ipAddress;
    private String deviceId;
    private String userAgent;

    @Column(nullable = false)
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    // Set after fraud analysis
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    private FraudDecision fraudDecision;

    @Column(length = 2000)
    private String fraudReasons;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime processedAt;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
