package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

public class SessionTokenTest {
    private static final Instant ISSUED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant LATER = ISSUED_AT.plusSeconds(60);
    private static final Instant REFRESH_END = ISSUED_AT.plus(Duration.ofDays(7));
    private static final UUID ID = UUID.randomUUID();
    private static final String TOKEN_HASH = "refresh-token-hash";

    @Test
    void expiresTheAccessTokenAfterFifteenMinutesAndTheRefreshTokenAfterSevenDays() {
        SessionToken token = token(null, null);

        assertThat(token.accessExpiresAt()).isEqualTo(ISSUED_AT.plus(Duration.ofMinutes(15)));
        assertThat(token.refreshExpiresAt()).isEqualTo(REFRESH_END);
    }

    @Test
    void canBeRefreshedOnlyBeforeTheRefreshTokenExpires() {
        SessionToken token = token(null, null);

        assertThat(token.canBeRefreshed(REFRESH_END.minusSeconds(1))).isTrue();
        assertThat(token.canBeRefreshed(REFRESH_END)).isFalse();
        assertThat(token.wasReplaced()).isFalse();
    }

    @Test
    void cannotBeRefreshedAgainAfterBeingReplaced() {
        SessionToken token = token(LATER, null);

        assertThat(token.wasReplaced()).isTrue();
        assertThat(token.canBeRefreshed(LATER)).isFalse();
    }

    @Test
    void cannotBeRefreshedAfterTheSessionIsRevoked() {
        SessionToken token = token(null, LATER);

        assertThat(token.canBeRefreshed(LATER)).isFalse();
        assertThat(token.wasReplaced()).isFalse();
    }

    @Test
    void requiresTheIdentificationHashAndIssueInstant() {
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(null, ID, ID, TOKEN_HASH, ISSUED_AT, null, null))
            .withMessage("id");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, null, ID, TOKEN_HASH, ISSUED_AT, null, null))
            .withMessage("sessionId");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, null, TOKEN_HASH, ISSUED_AT, null, null))
            .withMessage("userId");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, ID, null, ISSUED_AT, null, null))
            .withMessage("refreshTokenHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, ID, TOKEN_HASH, null, null, null))
            .withMessage("issuedAt");
    }

    private static SessionToken token(Instant replacedAt, Instant revokedAt) {
        return new SessionToken(ID, ID, ID, TOKEN_HASH, ISSUED_AT, replacedAt, revokedAt);
    }
}
