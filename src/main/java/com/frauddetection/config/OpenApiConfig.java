package com.frauddetection.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fraudDetectionOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fraud Detection Engine API")
                        .description("""
                                Enterprise-grade real-time fraud detection system.
                                
                                Supports:
                                - Real-time transaction risk scoring
                                - Multi-rule concurrent evaluation (Velocity, Geo-Anomaly, Card Testing, etc.)
                                - Alert management and case workflow
                                - Account behavioral profiling
                                - Operational dashboard metrics
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Fraud Operations Team")
                                .email("fraud-ops@example.com"))
                        .license(new License().name("MIT"))
                );
    }
}
