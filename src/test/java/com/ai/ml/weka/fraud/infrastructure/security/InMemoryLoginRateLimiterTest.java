package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class InMemoryLoginRateLimiterTest {
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final RateLimit LIMIT = new RateLimit(1, Duration.ofMinutes(1));

    private final Clock clock = mock(Clock.class);

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    @Test
    void refusesALoginAboveItsLimitWithoutAffectingOthers() {
        InMemoryLoginRateLimiter limiter = limiterTracking(10);

        assertThat(limiter.tryAcquire("maria")).isTrue();
        assertThat(limiter.tryAcquire("maria")).isFalse();
        assertThat(limiter.tryAcquire("joao")).isTrue();
    }

    @Test
    void countsCaseAndSurroundingSpaceVariationsAsTheSameLogin() {
        InMemoryLoginRateLimiter limiter = limiterTracking(10);
        limiter.tryAcquire("maria");

        assertThat(limiter.tryAcquire("  MARIA ")).isFalse();
    }

    @Test
    void countsHugeLoginsByTheirBeginningOnly() {
        InMemoryLoginRateLimiter limiter = limiterTracking(10);
        String huge = "a".repeat(10_000);
        limiter.tryAcquire(huge);

        assertThat(limiter.tryAcquire(huge + "b")).isFalse();
    }

    @Test
    void acceptsTheLoginAgainWhenTheWindowExpires() {
        InMemoryLoginRateLimiter limiter = limiterTracking(10);
        limiter.tryAcquire("maria");
        when(clock.instant()).thenReturn(NOW.plus(LIMIT.window()));

        assertThat(limiter.tryAcquire("maria")).isTrue();
    }

    @Test
    void letsANewLoginThroughUntrackedWhenFull() {
        InMemoryLoginRateLimiter limiter = limiterTracking(1);
        limiter.tryAcquire("maria");

        assertThat(limiter.tryAcquire("joao")).isTrue();
        assertThat(limiter.tryAcquire("joao")).isTrue();
        assertThat(limiter.tryAcquire("maria")).isFalse();
    }

    @Test
    void freesExpiredLoginsToTrackNewOnes() {
        InMemoryLoginRateLimiter limiter = limiterTracking(1);
        limiter.tryAcquire("maria");
        when(clock.instant()).thenReturn(NOW.plus(LIMIT.window()));

        assertThat(limiter.tryAcquire("joao")).isTrue();
        assertThat(limiter.tryAcquire("joao")).isFalse();
    }

    @Test
    void rejectsAnInvalidConfiguration() {
        assertThatThrownBy(() -> new InMemoryLoginRateLimiter(LIMIT, 0, clock))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new InMemoryLoginRateLimiter(null, 1, clock))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new InMemoryLoginRateLimiter(LIMIT, 1, null))
            .isInstanceOf(NullPointerException.class);
    }

    private InMemoryLoginRateLimiter limiterTracking(int maxTrackedLogins) {
        return new InMemoryLoginRateLimiter(LIMIT, maxTrackedLogins, clock);
    }
}
