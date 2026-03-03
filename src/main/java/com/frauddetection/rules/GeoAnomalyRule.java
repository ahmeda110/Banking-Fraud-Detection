package com.frauddetection.rules;

import com.frauddetection.engine.FraudAnalysisContext;
import com.frauddetection.engine.FraudRuleResult;
import com.frauddetection.model.Transaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Geographic Anomaly Rule: detects "impossible travel" — transactions
 * occurring in locations too far apart given the time elapsed between them.
 *
 * <p>Also flags transactions from known high-risk countries.
 */
@Component
public class GeoAnomalyRule implements FraudRule {

    @Value("${fraud.engine.geo.suspicious.distance.km:500}")
    private double suspiciousDistanceKm;

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double MAX_TRAVEL_SPEED_KMH = 900.0; // commercial aircraft speed

    // Countries with elevated fraud risk (illustrative — real systems use external feeds)
    private static final Set<String> HIGH_RISK_COUNTRIES = Set.of(
            "XX", "YY" // placeholder codes — would be populated from a threat intel feed
    );

    @Override
    public String getName() {
        return "GEO_ANOMALY";
    }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        Transaction current = context.getTransaction();

        // Check for high-risk country
        if (current.getCountryCode() != null && HIGH_RISK_COUNTRIES.contains(current.getCountryCode())) {
            return FraudRuleResult.trigger(
                    getName(),
                    30,
                    String.format("Transaction originated from high-risk country: %s", current.getCountryCode()),
                    FraudRuleResult.RiskLevel.HIGH
            );
        }

        // Impossible travel check against previous transaction
        if (context.hasPreviousTransaction()) {
            Transaction previous = context.getPreviousTransaction();

            if (hasCoordinates(current) && hasCoordinates(previous)) {
                double distanceKm = haversineDistance(
                        previous.getLatitude(), previous.getLongitude(),
                        current.getLatitude(), current.getLongitude()
                );

                if (distanceKm > suspiciousDistanceKm) {
                    Duration timeDiff = Duration.between(previous.getTimestamp(), current.getTimestamp()).abs();
                    double hours = timeDiff.toMinutes() / 60.0;
                    double requiredSpeedKmh = hours > 0 ? distanceKm / hours : Double.MAX_VALUE;

                    // Is the speed physically impossible?
                    if (requiredSpeedKmh > MAX_TRAVEL_SPEED_KMH) {
                        return FraudRuleResult.trigger(
                                getName(),
                                50,
                                String.format("Impossible travel: %.0f km in %.0f minutes (%.0f km/h required) from %s to %s",
                                        distanceKm, timeDiff.toMinutes(), requiredSpeedKmh,
                                        previous.getCity(), current.getCity()),
                                FraudRuleResult.RiskLevel.CRITICAL
                        );
                    }

                    // Suspicious distance even if speed is plausible
                    if (distanceKm > suspiciousDistanceKm) {
                        return FraudRuleResult.trigger(
                                getName(),
                                20,
                                String.format("Unusual location change: %.0f km from last transaction (%s → %s)",
                                        distanceKm, previous.getCity(), current.getCity()),
                                FraudRuleResult.RiskLevel.MEDIUM
                        );
                    }
                }
            }

            // Country change with short time gap
            if (current.getCountryCode() != null
                    && previous.getCountryCode() != null
                    && !current.getCountryCode().equals(previous.getCountryCode())) {
                Duration timeDiff = Duration.between(previous.getTimestamp(), current.getTimestamp()).abs();
                if (timeDiff.toHours() < 2) {
                    return FraudRuleResult.trigger(
                            getName(),
                            35,
                            String.format("Country change in under 2 hours: %s → %s",
                                    previous.getCountryCode(), current.getCountryCode()),
                            FraudRuleResult.RiskLevel.HIGH
                    );
                }
            }
        }

        return FraudRuleResult.pass(getName());
    }

    private boolean hasCoordinates(Transaction t) {
        return t.getLatitude() != null && t.getLongitude() != null;
    }

    /**
     * Haversine formula for great-circle distance between two lat/lon points.
     */
    private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}
