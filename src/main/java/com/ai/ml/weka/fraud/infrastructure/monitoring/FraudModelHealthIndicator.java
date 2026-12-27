package com.ai.ml.weka.fraud.infrastructure.monitoring;

import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class FraudModelHealthIndicator implements HealthIndicator {
    private final IFraudDetector fraudDetector;

    public FraudModelHealthIndicator(IFraudDetector fraudDetector) {
        this.fraudDetector = fraudDetector;
    }

    @Override
    public Health health() {
        return this.fraudDetector.isReady()
                ? Health.up().build()
                : Health.outOfService().build();
    }
}
