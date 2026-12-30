package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One access and refresh token pair. Each refresh replaces the pair by a new one of the same session.
 *
 * @param sessionId  shared by all pairs issued since the same login
 * @param replacedAt null until the refresh token is used
 * @param revokedAt  null until the session is ended
 */
public record SessionToken(UUID id, UUID sessionId, UUID userId, String accessTokenHash, String refreshTokenHash,
                           Instant issuedAt, Instant replacedAt, Instant revokedAt) {

    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REFRESH_LIFETIME = Duration.ofDays(7);

    public SessionToken {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(accessTokenHash, "accessTokenHash");
        Objects.requireNonNull(refreshTokenHash, "refreshTokenHash");
        Objects.requireNonNull(issuedAt, "issuedAt");
    }

    public boolean grantsAccess(Instant now) {
        return isCurrent() && now.isBefore(issuedAt.plus(ACCESS_LIFETIME));
    }

    public boolean canBeRefreshed(Instant now) {
        return isCurrent() && now.isBefore(issuedAt.plus(REFRESH_LIFETIME));
    }

    /** A replaced refresh token presented again means it was copied, so the session must be revoked. */
    public boolean wasReplaced() {
        return replacedAt != null;
    }

    public SessionToken replace(Instant now) {
        return new SessionToken(id, sessionId, userId, accessTokenHash, refreshTokenHash, issuedAt, now, revokedAt);
    }

    public SessionToken revoke(Instant now) {
        return new SessionToken(id, sessionId, userId, accessTokenHash, refreshTokenHash, issuedAt, replacedAt, now);
    }

    private boolean isCurrent() {
        return replacedAt == null && revokedAt == null;
    }
}
