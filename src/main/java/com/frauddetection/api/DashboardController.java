package com.frauddetection.api;

import com.frauddetection.service.DashboardMetrics;
import com.frauddetection.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST API exposing operational dashboard metrics.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Operational analytics and KPI metrics")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    @Operation(summary = "Get real-time dashboard metrics",
               description = "Returns KPIs including fraud rates, alert counts, and transaction volumes")
    public ResponseEntity<DashboardMetrics> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboardMetrics());
    }

    @GetMapping("/accounts/{accountId}")
    @Operation(summary = "Get account summary",
               description = "Returns transaction history and fraud profile for a specific account")
    public ResponseEntity<Map<String, Object>> getAccountSummary(@PathVariable String accountId) {
        return ResponseEntity.ok(dashboardService.getAccountSummary(accountId));
    }
}
