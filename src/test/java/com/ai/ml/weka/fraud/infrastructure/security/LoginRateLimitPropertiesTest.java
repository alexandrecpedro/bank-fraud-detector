package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class LoginRateLimitPropertiesTest {
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final int MAX_TRACKED_LOGINS = 100;

    @Test
    void exposesTheConfiguredLimit() {
        LoginRateLimitProperties properties =
            new LoginRateLimitProperties(MAX_ATTEMPTS, WINDOW, MAX_TRACKED_LOGINS);

        assertThat(properties.limit()).isEqualTo(new RateLimit(MAX_ATTEMPTS, WINDOW));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveMaxAttempts(int maxAttempts) {
        assertThatThrownBy(() -> new LoginRateLimitProperties(maxAttempts, WINDOW, MAX_TRACKED_LOGINS))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"PT0S", "PT-1S"})
    void rejectsMissingOrNonPositiveWindow(Duration window) {
        assertThatThrownBy(() -> new LoginRateLimitProperties(MAX_ATTEMPTS, window, MAX_TRACKED_LOGINS))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveMaxTrackedLogins(int maxTrackedLogins) {
        assertThatThrownBy(() -> new LoginRateLimitProperties(MAX_ATTEMPTS, WINDOW, maxTrackedLogins))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("max-tracked-logins");
    }
}
