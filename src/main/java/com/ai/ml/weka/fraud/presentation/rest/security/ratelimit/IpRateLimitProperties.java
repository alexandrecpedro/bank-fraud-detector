package com.ai.ml.weka.fraud.presentation.rest.security.ratelimit;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;

/**
 * Limits of requests per IP address, one for each {@link EIpRateLimitPolicy}.
 */
@ConfigurationProperties("fraud.security.ip-rate-limit")
public record IpRateLimitProperties(Map<EIpRateLimitPolicy, RateLimit> policies) {

    public IpRateLimitProperties {
        Objects.requireNonNull(policies, "policies must not be null");
        policies = Map.copyOf(policies);
        if (!policies.keySet().containsAll(EnumSet.allOf(EIpRateLimitPolicy.class))) {
            throw new IllegalArgumentException("every rate limit policy must be configured");
        }
    }

    public RateLimit limitOf(EIpRateLimitPolicy policy) {
        return policies.get(policy);
    }
}
