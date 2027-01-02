package com.ai.ml.weka.fraud.domain.model.throttling;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Attempts counted since the start of a fixed window.
 *
 * @param startedAt instant of the first attempt of the window
 * @param attempts  attempts counted, never far above the limit
 */
public record RateWindow(Instant startedAt, int attempts) {

    public RateWindow {
        Objects.requireNonNull(startedAt, "startedAt must not be null");
        if (attempts < 1) {
            throw new IllegalArgumentException("attempts must be positive");
        }
    }

    public static RateWindow openedAt(Instant now) {
        return new RateWindow(now, 1);
    }

    public boolean isExpired(Instant now, RateLimit limit) {
        return !now.isBefore(startedAt.plus(limit.window()));
    }

    /** Counts one more attempt, opening a new window when this one has expired. */
    public RateWindow register(Instant now, RateLimit limit) {
        if (isExpired(now, limit)) {
            return openedAt(now);
        }
        return new RateWindow(startedAt, Math.min(attempts, limit.maxAttempts()) + 1);
    }

    public boolean isWithin(RateLimit limit) {
        return attempts <= limit.maxAttempts();
    }

    /** Time left until the window closes; zero when it has already expired. */
    public Duration remaining(Instant now, RateLimit limit) {
        Duration left = Duration.between(now, startedAt.plus(limit.window()));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
