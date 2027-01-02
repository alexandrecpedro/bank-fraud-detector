package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import com.ai.ml.weka.fraud.domain.model.throttling.RateWindow;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiter kept in memory, so it is valid for a single application instance.
 *
 * <p>The number of tracked keys is bounded. When it is full of windows still open, a new key is let through
 * without being tracked: refusing it would let an attacker lock every client out. Concurrent calls may exceed
 * the bound by a few entries.
 */
public class InMemoryRateLimiter implements IRateLimiter {

    private static final int MAX_KEY_LENGTH = 100;

    private final Map<String, TrackedWindow> windows = new ConcurrentHashMap<>();
    private final int maxTrackedKeys;
    private final Clock clock;

    public InMemoryRateLimiter(int maxTrackedKeys, Clock clock) {
        if (maxTrackedKeys < 1) {
            throw new IllegalArgumentException("maxTrackedKeys must be positive");
        }
        this.maxTrackedKeys = maxTrackedKeys;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Duration tryAcquire(String key, RateLimit limit) {
        Instant now = clock.instant();
        String boundedKey = bounded(key);
        if (!windows.containsKey(boundedKey) && !hasRoom(now)) {
            return Duration.ZERO;
        }
        RateWindow window = windows.compute(boundedKey, (ignored, tracked) -> tracked == null
                ? new TrackedWindow(RateWindow.openedAt(now), limit)
                : tracked.register(now, limit))
            .window();
        return window.isWithin(limit) ? Duration.ZERO : window.remaining(now, limit);
    }

    private boolean hasRoom(Instant now) {
        if (windows.size() >= maxTrackedKeys) {
            windows.values().removeIf(tracked -> tracked.isExpired(now));
        }
        return windows.size() < maxTrackedKeys;
    }

    /** Cut so that a huge input cannot take up memory. */
    private static String bounded(String key) {
        return key.substring(0, Math.min(key.length(), MAX_KEY_LENGTH));
    }

    /** A window with the limit it is counted under, needed to know when it can be discarded. */
    private record TrackedWindow(RateWindow window, RateLimit limit) {

        private TrackedWindow register(Instant now, RateLimit currentLimit) {
            return new TrackedWindow(window.register(now, currentLimit), currentLimit);
        }

        private boolean isExpired(Instant now) {
            return window.isExpired(now, limit);
        }
    }
}
