package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.ILoginRateLimiter;
import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import com.ai.ml.weka.fraud.domain.model.throttling.RateWindow;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Login rate limiter kept in memory, so it is valid for a single application instance.
 *
 * <p>The number of tracked logins is bounded. When it is full of windows still open, a new login is let through
 * without being tracked: refusing it would let an attacker lock every user out, and the account lock still
 * protects existing accounts. Concurrent calls may exceed the bound by a few entries.
 */
public class InMemoryLoginRateLimiter implements ILoginRateLimiter {

    private static final int MAX_KEY_LENGTH = 100;

    private final Map<String, RateWindow> windows = new ConcurrentHashMap<>();
    private final RateLimit limit;
    private final int maxTrackedLogins;
    private final Clock clock;

    public InMemoryLoginRateLimiter(RateLimit limit, int maxTrackedLogins, Clock clock) {
        if (maxTrackedLogins < 1) {
            throw new IllegalArgumentException("maxTrackedLogins must be positive");
        }
        this.limit = Objects.requireNonNull(limit, "limit must not be null");
        this.maxTrackedLogins = maxTrackedLogins;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public boolean tryAcquire(String login) {
        Instant now = clock.instant();
        String key = keyOf(login);
        if (!windows.containsKey(key) && !hasRoom(now)) {
            return true;
        }
        return windows.compute(key, (ignored, window) -> window == null
                ? RateWindow.openedAt(now)
                : window.register(now, limit))
            .isWithin(limit);
    }

    private boolean hasRoom(Instant now) {
        if (windows.size() >= maxTrackedLogins) {
            windows.values().removeIf(window -> window.isExpired(now, limit));
        }
        return windows.size() < maxTrackedLogins;
    }

    /** Same normalization as a username; cut so that a huge input cannot take up memory. */
    private static String keyOf(String login) {
        String normalized = login.strip().toLowerCase(Locale.ROOT);
        return normalized.substring(0, Math.min(normalized.length(), MAX_KEY_LENGTH));
    }
}
