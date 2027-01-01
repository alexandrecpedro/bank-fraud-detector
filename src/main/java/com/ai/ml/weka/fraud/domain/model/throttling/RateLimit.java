package com.ai.ml.weka.fraud.domain.model.throttling;

import java.time.Duration;

/**
 * How many attempts are accepted inside a period of time.
 *
 * @param maxAttempts attempts accepted in each window
 * @param window      how long the attempts are counted together
 */
public record RateLimit(int maxAttempts, Duration window) {

    public RateLimit {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        if (window == null || !window.isPositive()) {
            throw new IllegalArgumentException("window must be positive");
        }
    }
}
