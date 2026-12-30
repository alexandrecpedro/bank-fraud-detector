package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class LoginAttemptsTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant LOCK_END = NOW.plus(Duration.ofMinutes(15));

    @Test
    void startsWithoutFailuresAndUnlocked() {
        LoginAttempts attempts = LoginAttempts.none();

        assertThat(attempts.failures()).isZero();
        assertThat(attempts.isLocked(NOW)).isFalse();
    }

    @Test
    void staysUnlockedBeforeTheFifthFailure() {
        LoginAttempts attempts = failTimes(4);

        assertThat(attempts.failures()).isEqualTo(4);
        assertThat(attempts.isLocked(NOW)).isFalse();
    }

    @Test
    void locksAtTheFifthFailureForFifteenMinutes() {
        LoginAttempts attempts = failTimes(5);

        assertThat(attempts.lockedUntil()).isEqualTo(LOCK_END);
        assertThat(attempts.isLocked(LOCK_END.minusSeconds(1))).isTrue();
        assertThat(attempts.isLocked(LOCK_END)).isFalse();
    }

    @Test
    void doesNotExtendTheLockWithFailuresWhileLocked() {
        LoginAttempts locked = failTimes(5);

        assertThat(locked.registerFailure(NOW.plusSeconds(60))).isSameAs(locked);
    }

    @Test
    void startsCountingAgainAfterTheLockExpires() {
        LoginAttempts attempts = failTimes(5).registerFailure(LOCK_END);

        assertThat(attempts).isEqualTo(new LoginAttempts(1, null));
    }

    @Test
    void rejectsANegativeNumberOfFailures() {
        assertThatThrownBy(() -> new LoginAttempts(-1, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("failures must not be negative");
    }

    private static LoginAttempts failTimes(int times) {
        LoginAttempts attempts = LoginAttempts.none();
        for (int i = 0; i < times; i++) {
            attempts = attempts.registerFailure(NOW);
        }
        return attempts;
    }
}
