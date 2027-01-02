package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;

import java.time.Duration;

/** Counts requests per key in fixed time windows. */
public interface IRateLimiter {

    /**
     * Registers an attempt for the key under the given rateLimit.
     *
     * @return zero when the attempt is accepted, otherwise the time left until the key is accepted again
     */
    Duration tryAcquire(String key, RateLimit rateLimit);
}
