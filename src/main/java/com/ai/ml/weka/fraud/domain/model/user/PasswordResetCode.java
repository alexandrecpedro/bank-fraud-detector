package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Single-use code that lets a user set a new password. Only its hash is kept.
 *
 * @param usedAt null until the code is used or discarded
 */
public record PasswordResetCode(UUID id, UUID userId, String codeHash, Instant issuedAt, Instant usedAt) {

    private static final Duration LIFETIME = Duration.ofMinutes(30);

    public PasswordResetCode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(codeHash, "codeHash");
        Objects.requireNonNull(issuedAt, "issuedAt");
    }

    public boolean isUsable(Instant now) {
        return usedAt == null && now.isBefore(issuedAt.plus(LIFETIME));
    }

    public PasswordResetCode use(Instant now) {
        return new PasswordResetCode(id, userId, codeHash, issuedAt, now);
    }
}
