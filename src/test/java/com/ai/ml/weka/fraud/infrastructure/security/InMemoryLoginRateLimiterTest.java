package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InMemoryLoginRateLimiterTest {
    private static final RateLimit LIMIT = new RateLimit(5, Duration.ofMinutes(1));

    @Mock
    private IRateLimiter rateLimiter;

    @Test
    void acceptsALoginWithNoTimeToWait() {
        when(this.rateLimiter.tryAcquire("alice", LIMIT)).thenReturn(Duration.ZERO);

        assertThat(loginRateLimiter().tryAcquire("alice")).isTrue();
    }

    @Test
    void refusesALoginThatHasToWait() {
        when(this.rateLimiter.tryAcquire("alice", LIMIT)).thenReturn(Duration.ofSeconds(30));

        assertThat(loginRateLimiter().tryAcquire("alice")).isFalse();
    }

    @Test
    void countsCaseAndSurroundingSpaceVariationsAsTheSameLogin() {
        when(this.rateLimiter.tryAcquire("alice", LIMIT)).thenReturn(Duration.ofSeconds(30));

        assertThat(loginRateLimiter().tryAcquire("  ALICE ")).isFalse();
    }

    @Test
    void rejectsAnInvalidConfiguration() {
        assertThatNullPointerException().isThrownBy(() -> new InMemoryLoginRateLimiter(null, LIMIT));
        assertThatNullPointerException().isThrownBy(() -> new InMemoryLoginRateLimiter(this.rateLimiter, null));
    }

    private InMemoryLoginRateLimiter loginRateLimiter() {
        return new InMemoryLoginRateLimiter(this.rateLimiter, LIMIT);
    }
}
