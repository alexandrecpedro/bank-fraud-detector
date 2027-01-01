package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The refresh token of a session. It is issued at login and stays the same until it expires or the user logs out,
 * while short-lived access tokens are renewed with it. The access token is a signed JWT and is not stored.
 *
 * @param sessionId identifies the login that created the token
 * @param issuedAt  instant of the login
 * @param revokedAt null until the session is ended
 */
public record SessionToken(UUID id, UUID sessionId, UUID userId, String refreshTokenHash,
                           Instant issuedAt, Instant revokedAt) {

    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REFRESH_LIFETIME = Duration.ofHours(4);
    // JWT dates have second precision: with less than this left, a new token would be born expired.
    private static final Duration MINIMUM_ACCESS_LIFETIME = Duration.ofSeconds(1);

    public SessionToken {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(refreshTokenHash, "refreshTokenHash");
        Objects.requireNonNull(issuedAt, "issuedAt");
    }

    /**
     * Expiry of an access token issued at the given instant. It never outlives the refresh token.
     *
     * @throws InvalidCredentialsException if the session no longer allows new access tokens
     */
    public Instant accessExpiresAt(Instant accessIssuedAt) {
        if (!canBeRefreshed(accessIssuedAt)) {
            throw new InvalidCredentialsException();
        }
        Instant expiresAt = accessIssuedAt.plus(ACCESS_LIFETIME);
        return expiresAt.isBefore(refreshExpiresAt()) ? expiresAt : refreshExpiresAt();
    }

    public Instant refreshExpiresAt() {
        return issuedAt.plus(REFRESH_LIFETIME);
    }

    public boolean canBeRefreshed(Instant now) {
        return revokedAt == null && !now.plus(MINIMUM_ACCESS_LIFETIME).isAfter(refreshExpiresAt());
    }
}
