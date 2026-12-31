package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

public class IssuedTokensTest {
    private static final Instant EXPIRES_AT = Instant.parse("2026-01-01T10:15:00Z");

    @Test
    void requiresBothTokensAndTheirExpirations() {
        assertThatNullPointerException()
            .isThrownBy(() -> new IssuedTokens(null, EXPIRES_AT, "refresh", EXPIRES_AT))
            .withMessage("accessToken");
        assertThatNullPointerException()
            .isThrownBy(() -> new IssuedTokens("access", null, "refresh", EXPIRES_AT))
            .withMessage("accessExpiresAt");
        assertThatNullPointerException()
            .isThrownBy(() -> new IssuedTokens("access", EXPIRES_AT, null, EXPIRES_AT))
            .withMessage("refreshToken");
        assertThatNullPointerException()
            .isThrownBy(() -> new IssuedTokens("access", EXPIRES_AT, "refresh", null))
            .withMessage("refreshExpiresAt");
    }

    @Test
    void neverExposesTheTokensAsText() {
        assertThat(new IssuedTokens("access", EXPIRES_AT, "refresh", EXPIRES_AT))
            .hasToString("IssuedTokens[***]");
    }
}
