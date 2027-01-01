package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Settings of the limit of login attempts per login.
 *
 * @param maxAttempts      attempts accepted for one login within a window
 * @param window           how long a window lasts
 * @param maxTrackedLogins logins counted at the same time, which bounds the memory used
 */
@ConfigurationProperties(LoginRateLimitProperties.PREFIX)
public record LoginRateLimitProperties(int maxAttempts, Duration window, int maxTrackedLogins) {

    public static final String PREFIX = "fraud.security.login-rate-limit";

    public LoginRateLimitProperties {
        new RateLimit(maxAttempts, window);
        if (maxTrackedLogins < 1) {
            throw new IllegalStateException(PREFIX + ".max-tracked-logins must be positive!");
        }
    }

    public RateLimit limit() {
        return new RateLimit(maxAttempts, window);
    }
}
