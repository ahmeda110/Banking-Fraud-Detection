package com.frauddetection.engine;

import com.frauddetection.model.FraudDecision;
import com.frauddetection.rules.FraudRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Core fraud detection engine that runs all registered rules concurrently
 * against a transaction context and aggregates results into a final decision.
 *
 * <p>Rules are executed in parallel using a dedicated thread pool to minimize
 * latency. Results are aggregated by summing risk scores and applying
 * configurable thresholds to determine APPROVE / REVIEW / BLOCK.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FraudDetectionEngine {

    private final List<FraudRule> rules;

    @Value("${fraud.engine.risk.score.block.threshold:80}")
    private int blockThreshold;

    @Value("${fraud.engine.risk.score.review.threshold:50}")
    private int reviewThreshold;

    @Value("${fraud.engine.thread.pool.core:4}")
    private int threadPoolCore;

    private ExecutorService executor;

    @jakarta.annotation.PostConstruct
    private void initExecutor() {
        this.executor = new ThreadPoolExecutor(
                threadPoolCore,
                threadPoolCore * 2,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100),
                new ThreadFactory() {
                    private int count = 0;
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread t = new Thread(r, "fraud-rule-worker-" + ++count);
                        t.setDaemon(true);
                        return t;
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        log.info("FraudDetectionEngine initialized with {} rules on {}-thread pool",
                rules.size(), threadPoolCore);
    }

    @jakarta.annotation.PreDestroy
    private void shutdownExecutor() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Evaluate all enabled rules concurrently against the given context.
     *
     * @param context pre-built analysis context for this transaction
     * @return aggregated analysis result with decision and full rule breakdown
     */
    public FraudAnalysisResult analyze(FraudAnalysisContext context) {
        long startTime = System.currentTimeMillis();
        String transactionId = context.getTransaction().getId();

        log.debug("Starting fraud analysis for transaction: {}", transactionId);

        List<FraudRule> enabledRules = rules.stream()
                .filter(FraudRule::isEnabled)
                .toList();

        // Submit all rules as concurrent tasks
        List<Future<FraudRuleResult>> futures = new ArrayList<>();
        for (FraudRule rule : enabledRules) {
            futures.add(executor.submit(() -> {
                try {
                    return rule.evaluate(context);
                } catch (Exception e) {
                    log.error("Rule {} failed for transaction {}: {}", rule.getName(), transactionId, e.getMessage(), e);
                    return FraudRuleResult.pass(rule.getName()); // Fail open on rule error
                }
            }));
        }

        // Collect all results
        List<FraudRuleResult> results = new ArrayList<>();
        for (Future<FraudRuleResult> future : futures) {
            try {
                results.add(future.get(2, TimeUnit.SECONDS));
            } catch (TimeoutException e) {
                log.warn("Rule timed out for transaction {}", transactionId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Rule evaluation interrupted for transaction {}", transactionId);
            } catch (ExecutionException e) {
                log.error("Rule execution failed for transaction {}: {}", transactionId, e.getMessage());
            }
        }

        int totalScore = results.stream()
                .mapToInt(FraudRuleResult::getScoreContribution)
                .sum();

        // Cap at 100
        totalScore = Math.min(totalScore, 100);

        FraudDecision decision = determineDecision(totalScore);
        long processingTime = System.currentTimeMillis() - startTime;

        log.info("Transaction {} | Score: {} | Decision: {} | Time: {}ms",
                transactionId, totalScore, decision, processingTime);

        return FraudAnalysisResult.builder()
                .transactionId(transactionId)
                .totalRiskScore(totalScore)
                .decision(decision)
                .ruleResults(results)
                .processingTimeMs(processingTime)
                .build();
    }

    private FraudDecision determineDecision(int score) {
        if (score >= blockThreshold) return FraudDecision.BLOCK;
        if (score >= reviewThreshold) return FraudDecision.REVIEW;
        return FraudDecision.APPROVE;
    }

    /**
     * @return the number of active rules registered in this engine
     */
    public int getRuleCount() {
        return (int) rules.stream().filter(FraudRule::isEnabled).count();
    }
}
