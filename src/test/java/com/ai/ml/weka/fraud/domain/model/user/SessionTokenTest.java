package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class SessionTokenTest {
    private static final Instant ISSUED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant REFRESH_END = ISSUED_AT.plus(Duration.ofHours(4));
    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final UUID ID = UUID.randomUUID();
    private static final String TOKEN_HASH = "refresh-token-hash";

    @Test
    void expiresTheRefreshTokenFourHoursAfterTheLogin() {
        assertThat(token(null).refreshExpiresAt()).isEqualTo(REFRESH_END);
    }

    @Test
    void expiresEachAccessTokenFifteenMinutesAfterItIsIssued() {
        SessionToken token = token(null);
        Instant renewedAt = ISSUED_AT.plus(Duration.ofHours(1));

        assertThat(token.accessExpiresAt(ISSUED_AT)).isEqualTo(ISSUED_AT.plus(ACCESS_LIFETIME));
        assertThat(token.accessExpiresAt(renewedAt)).isEqualTo(renewedAt.plus(ACCESS_LIFETIME));
    }

    @Test
    void neverLetsTheAccessTokenOutliveTheRefreshToken() {
        Instant nearTheEnd = REFRESH_END.minus(Duration.ofMinutes(5));

        assertThat(token(null).accessExpiresAt(nearTheEnd)).isEqualTo(REFRESH_END);
    }

    @Test
    void canBeRefreshedWhileAtLeastOneSecondIsLeft() {
        SessionToken token = token(null);

        assertThat(token.canBeRefreshed(REFRESH_END.minusSeconds(1))).isTrue();
        assertThat(token.canBeRefreshed(REFRESH_END.minusMillis(999))).isFalse();
        assertThat(token.canBeRefreshed(REFRESH_END)).isFalse();
    }

    @Test
    void refusesToIssueAnAccessTokenThatWouldBeBornExpired() {
        SessionToken token = token(null);

        assertThatThrownBy(() -> token.accessExpiresAt(REFRESH_END))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage(EErrorMessage.INVALID_CREDENTIALS.message());
    }

    @Test
    void cannotBeRefreshedAfterTheSessionIsRevoked() {
        SessionToken token = token(ISSUED_AT.plusSeconds(60));
        Instant now = ISSUED_AT.plusSeconds(120);

        assertThat(token.canBeRefreshed(now)).isFalse();
        assertThatThrownBy(() -> token.accessExpiresAt(now))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage(EErrorMessage.INVALID_CREDENTIALS.message());
    }

    @Test
    void requiresTheIdentificationHashAndIssueInstant() {
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(null, ID, ID, TOKEN_HASH, ISSUED_AT, null))
            .withMessage("id");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, null, ID, TOKEN_HASH, ISSUED_AT, null))
            .withMessage("sessionId");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, null, TOKEN_HASH, ISSUED_AT, null))
            .withMessage("userId");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, ID, null, ISSUED_AT, null))
            .withMessage("refreshTokenHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new SessionToken(ID, ID, ID, TOKEN_HASH, null, null))
            .withMessage("issuedAt");
    }

    private static SessionToken token(Instant revokedAt) {
        return new SessionToken(ID, ID, ID, TOKEN_HASH, ISSUED_AT, revokedAt);
    }
}
