package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
public class InMemoryRateLimiterTest {
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final RateLimit ONE_PER_WINDOW = new RateLimit(1, WINDOW);
    private static final RateLimit TWO_PER_WINDOW = new RateLimit(2, WINDOW);

    @Mock
    private Clock clock;

    @BeforeEach
    void setTheTime() {
        timeIs(NOW);
    }

    @Test
    void refusesAKeyAboveItsLimitAndTellsHowLongToWait() {
        InMemoryRateLimiter limiter = limiterTracking(10);
        limiter.tryAcquire("first", ONE_PER_WINDOW);
        timeIs(NOW.plusSeconds(20));

        assertThat(limiter.tryAcquire("first", ONE_PER_WINDOW)).isEqualTo(Duration.ofSeconds(40));
        assertThat(limiter.tryAcquire("second", ONE_PER_WINDOW)).isZero();
    }

    @Test
    void appliesTheLimitGivenForEachKey() {
        InMemoryRateLimiter limiter = limiterTracking(10);
        limiter.tryAcquire("strict", ONE_PER_WINDOW);
        limiter.tryAcquire("lenient", TWO_PER_WINDOW);

        assertThat(limiter.tryAcquire("strict", ONE_PER_WINDOW)).isPositive();
        assertThat(limiter.tryAcquire("lenient", TWO_PER_WINDOW)).isZero();
    }

    @Test
    void acceptsTheKeyAgainWhenTheWindowExpires() {
        InMemoryRateLimiter limiter = limiterTracking(10);
        limiter.tryAcquire("first", ONE_PER_WINDOW);
        timeIs(NOW.plus(WINDOW));

        assertThat(limiter.tryAcquire("first", ONE_PER_WINDOW)).isZero();
    }

    @Test
    void countsHugeKeysByTheirBeginningOnly() {
        InMemoryRateLimiter limiter = limiterTracking(10);
        String beginning = "a".repeat(100);
        limiter.tryAcquire(beginning + "first", ONE_PER_WINDOW);

        assertThat(limiter.tryAcquire(beginning + "second", ONE_PER_WINDOW)).isPositive();
    }

    @Test
    void letsANewKeyThroughUntrackedWhenFull() {
        InMemoryRateLimiter limiter = limiterTracking(1);
        limiter.tryAcquire("tracked", ONE_PER_WINDOW);

        assertThat(limiter.tryAcquire("untracked", ONE_PER_WINDOW)).isZero();
        assertThat(limiter.tryAcquire("untracked", ONE_PER_WINDOW)).isZero();
        assertThat(limiter.tryAcquire("tracked", ONE_PER_WINDOW)).isPositive();
    }

    @Test
    void freesExpiredKeysToTrackNewOnes() {
        InMemoryRateLimiter limiter = limiterTracking(1);
        limiter.tryAcquire("old", ONE_PER_WINDOW);
        timeIs(NOW.plus(WINDOW));
        limiter.tryAcquire("new", ONE_PER_WINDOW);

        assertThat(limiter.tryAcquire("new", ONE_PER_WINDOW)).isPositive();
    }

    @Test
    void rejectsAnInvalidConfiguration() {
        assertThatIllegalArgumentException().isThrownBy(() -> limiterTracking(0));
        assertThatNullPointerException().isThrownBy(() -> new InMemoryRateLimiter(1, null));
    }

    private InMemoryRateLimiter limiterTracking(int maxTrackedKeys) {
        return new InMemoryRateLimiter(maxTrackedKeys, clock);
    }

    private void timeIs(Instant instant) {
        lenient().when(clock.instant()).thenReturn(instant);
    }
}
