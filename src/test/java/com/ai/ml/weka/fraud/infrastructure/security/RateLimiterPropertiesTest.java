package com.ai.ml.weka.fraud.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class RateLimiterPropertiesTest {
    private static final int MAX_TRACKED_CLIENTS = 100;

    @Test
    void exposesTheConfiguredBound() {
        RateLimiterProperties properties = new RateLimiterProperties(MAX_TRACKED_CLIENTS);

        assertThat(properties.maxTrackedClients()).isEqualTo(MAX_TRACKED_CLIENTS);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveMaxTrackedClients(int maxTrackedClients) {
        assertThatThrownBy(() -> new RateLimiterProperties(maxTrackedClients))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("max-tracked-clients");
    }
}
