package com.frauddetection.api;

import com.frauddetection.engine.FraudAnalysisResult;
import com.frauddetection.model.Transaction;
import com.frauddetection.service.FraudDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for transaction submission and retrieval.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Submit and query transactions")
public class TransactionController {

    private final FraudDetectionService fraudDetectionService;

    @PostMapping
    @Operation(summary = "Submit a transaction for fraud analysis",
               description = "Runs the full fraud detection pipeline and returns a risk score and decision")
    public ResponseEntity<TransactionResponse> submitTransaction(@Valid @RequestBody Transaction transaction) {
        FraudAnalysisResult result = fraudDetectionService.processTransaction(transaction);

        TransactionResponse response = TransactionResponse.builder()
                .transactionId(result.getTransactionId())
                .riskScore(result.getTotalRiskScore())
                .decision(result.getDecision())
                .triggeredRules(result.buildTriggeredRuleNames())
                .reasons(result.buildReasonSummary())
                .processingTimeMs(result.getProcessingTimeMs())
                .build();

        HttpStatus status = switch (result.getDecision()) {
            case APPROVE -> HttpStatus.OK;
            case REVIEW  -> HttpStatus.ACCEPTED;
            case BLOCK   -> HttpStatus.FORBIDDEN;
        };

        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a transaction by ID")
    public ResponseEntity<Transaction> getTransaction(@PathVariable String id) {
        return fraudDetectionService.getTransaction(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Get all transactions for an account")
    public ResponseEntity<List<Transaction>> getAccountTransactions(@PathVariable String accountId) {
        return ResponseEntity.ok(fraudDetectionService.getTransactionsByAccount(accountId));
    }
}
