package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Duration;
import java.time.Instant;

/**
 * Failed logins of a user. Too many failures lock the login for a while.
 *
 * @param lockedUntil null while the login has not been locked
 */
public record LoginAttempts(int failures, Instant lockedUntil) {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    public LoginAttempts {
        if (failures < 0) {
            throw new IllegalArgumentException("failures must not be negative");
        }
    }

    public static LoginAttempts none() {
        return new LoginAttempts(0, null);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    public LoginAttempts registerFailure(Instant now) {
        if (isLocked(now)) {
            return this;
        }
        int count = lockedUntil == null ? failures + 1 : 1;
        Instant until = count >= MAX_FAILURES ? now.plus(LOCK_DURATION) : null;
        return new LoginAttempts(count, until);
    }
}
