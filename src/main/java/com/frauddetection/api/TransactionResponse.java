package com.frauddetection.api;

import com.frauddetection.model.FraudDecision;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TransactionResponse {
    private String transactionId;
    private int riskScore;
    private FraudDecision decision;
    private String triggeredRules;
    private String reasons;
    private long processingTimeMs;
}
