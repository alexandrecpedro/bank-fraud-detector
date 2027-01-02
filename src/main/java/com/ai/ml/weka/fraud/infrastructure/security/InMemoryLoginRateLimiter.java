package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.ILoginRateLimiter;
import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;

import java.util.Locale;
import java.util.Objects;

/**
 * Limits the attempts of each login, treating the variations of a username as the same one.
 */
public class InMemoryLoginRateLimiter implements ILoginRateLimiter {

    private final IRateLimiter rateLimiter;
    private final RateLimit limit;

    public InMemoryLoginRateLimiter(IRateLimiter rateLimiter, RateLimit limit) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter must not be null");
        this.limit = Objects.requireNonNull(limit, "limit must not be null");
    }

    @Override
    public boolean tryAcquire(String login) {
        return rateLimiter.tryAcquire(keyOf(login), limit).isZero();
    }

    /** Same normalization as a username. */
    private static String keyOf(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }
}
