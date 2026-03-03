package com.frauddetection.api;

import com.frauddetection.model.AlertStatus;
import com.frauddetection.model.FraudAlert;
import com.frauddetection.service.FraudDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for fraud alert management and case workflow.
 */
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
@Tag(name = "Alerts", description = "Fraud alert case management")
public class AlertController {

    private final FraudDetectionService fraudDetectionService;

    @GetMapping
    @Operation(summary = "Get all active fraud alerts")
    public ResponseEntity<List<FraudAlert>> getActiveAlerts() {
        return ResponseEntity.ok(fraudDetectionService.getActiveAlerts());
    }

    @GetMapping("/{alertId}")
    @Operation(summary = "Get a specific alert by ID")
    public ResponseEntity<FraudAlert> getAlert(@PathVariable String alertId) {
        return fraudDetectionService.getAlert(alertId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{alertId}/resolve")
    @Operation(summary = "Resolve a fraud alert",
               description = "Closes a fraud alert with a resolution — either confirmed fraud or false positive")
    public ResponseEntity<FraudAlert> resolveAlert(
            @PathVariable String alertId,
            @Valid @RequestBody AlertResolutionRequest request) {

        FraudAlert resolved = fraudDetectionService.resolveAlert(
                alertId,
                request.getResolvedBy(),
                request.getResolution(),
                request.getNotes()
        );

        return ResponseEntity.ok(resolved);
    }

    @Data
    @Builder
    public static class AlertResolutionRequest {
        @NotBlank(message = "Resolver name is required")
        private String resolvedBy;

        @NotNull(message = "Resolution status is required")
        private AlertStatus resolution;

        private String notes;
    }
}
