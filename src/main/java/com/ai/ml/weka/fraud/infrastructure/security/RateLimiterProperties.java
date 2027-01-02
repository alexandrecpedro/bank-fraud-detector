package com.ai.ml.weka.fraud.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the request limiter kept in memory.
 *
 * @param maxTrackedClients clients counted at the same time, which bounds the memory used
 */
@ConfigurationProperties(RateLimiterProperties.PREFIX)
public record RateLimiterProperties(int maxTrackedClients) {

    public static final String PREFIX = "fraud.security.rate-limiter";

    public RateLimiterProperties {
        if (maxTrackedClients < 1) {
            throw new IllegalStateException(PREFIX + ".max-tracked-clients must be positive!");
        }
    }
}
