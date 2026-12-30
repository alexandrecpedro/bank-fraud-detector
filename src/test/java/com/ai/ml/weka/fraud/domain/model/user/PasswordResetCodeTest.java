package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

public class PasswordResetCodeTest {
    private static final Instant ISSUED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant EXPIRES_AT = ISSUED_AT.plus(Duration.ofMinutes(30));
    private static final UUID ID = UUID.randomUUID();
    private static final String CODE_HASH = "reset-code-hash";

    @Test
    void isUsableForThirtyMinutes() {
        PasswordResetCode code = new PasswordResetCode(ID, ID, CODE_HASH, ISSUED_AT, null);

        assertThat(code.isUsable(EXPIRES_AT.minusSeconds(1))).isTrue();
        assertThat(code.isUsable(EXPIRES_AT)).isFalse();
    }

    @Test
    void isNotUsableAfterBeingUsed() {
        PasswordResetCode code = new PasswordResetCode(ID, ID, CODE_HASH, ISSUED_AT, ISSUED_AT.plusSeconds(60));

        assertThat(code.isUsable(ISSUED_AT.plusSeconds(120))).isFalse();
    }

    @Test
    void requiresTheIdentificationHashAndIssueInstant() {
        assertThatNullPointerException()
            .isThrownBy(() -> new PasswordResetCode(null, ID, CODE_HASH, ISSUED_AT, null))
            .withMessage("id");
        assertThatNullPointerException()
            .isThrownBy(() -> new PasswordResetCode(ID, null, CODE_HASH, ISSUED_AT, null))
            .withMessage("userId");
        assertThatNullPointerException()
            .isThrownBy(() -> new PasswordResetCode(ID, ID, null, ISSUED_AT, null))
            .withMessage("codeHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new PasswordResetCode(ID, ID, CODE_HASH, null, null))
            .withMessage("issuedAt");
    }
}
