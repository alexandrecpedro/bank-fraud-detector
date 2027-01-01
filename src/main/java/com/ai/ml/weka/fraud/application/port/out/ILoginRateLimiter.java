package com.ai.ml.weka.fraud.application.port.out;

/**
 * Limits how often a login can be tried, whether or not an account exists for it.
 */
public interface ILoginRateLimiter {

    /**
     * Counts one attempt for the login.
     *
     * @return {@code false} when the login has exceeded its limit for the current window
     */
    boolean tryAcquire(String login);
}
