package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One refresh token of a session. Each refresh replaces it by a new one of the same session.
 * The access token is a signed JWT and is not stored.
 *
 * @param sessionId  shared by all tokens issued since the same login
 * @param replacedAt null until the refresh token is used
 * @param revokedAt  null until the session is ended
 */
public record SessionToken(UUID id, UUID sessionId, UUID userId, String refreshTokenHash,
                           Instant issuedAt, Instant replacedAt, Instant revokedAt) {

    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REFRESH_LIFETIME = Duration.ofDays(7);

    public SessionToken {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(refreshTokenHash, "refreshTokenHash");
        Objects.requireNonNull(issuedAt, "issuedAt");
    }

    /** Expiry of the access token issued together with this refresh token. */
    public Instant accessExpiresAt() {
        return issuedAt.plus(ACCESS_LIFETIME);
    }

    public Instant refreshExpiresAt() {
        return issuedAt.plus(REFRESH_LIFETIME);
    }

    public boolean canBeRefreshed(Instant now) {
        return replacedAt == null && revokedAt == null && now.isBefore(refreshExpiresAt());
    }

    /** A replaced refresh token presented again means it was copied, so the session must be revoked. */
    public boolean wasReplaced() {
        return replacedAt != null;
    }

    public SessionToken replace(Instant now) {
        return new SessionToken(id, sessionId, userId, refreshTokenHash, issuedAt, now, revokedAt);
    }

    public SessionToken revoke(Instant now) {
        return new SessionToken(id, sessionId, userId, refreshTokenHash, issuedAt, replacedAt, now);
    }
}
