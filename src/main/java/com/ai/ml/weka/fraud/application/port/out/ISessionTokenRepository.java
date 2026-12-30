package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.SessionToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Stores the refresh tokens of the sessions. Tokens are only known by their hashes. */
public interface ISessionTokenRepository {

    void save(SessionToken token);

    Optional<SessionToken> findByRefreshTokenHash(String refreshTokenHash);

    /**
     * Marks a token as used, as a single atomic operation.
     *
     * @return false if it had already been replaced or revoked
     */
    boolean markReplaced(UUID tokenId, Instant now);

    boolean isSessionActive(UUID sessionId);

    void revokeSession(UUID sessionId, Instant now);

    void revokeAllByUserId(UUID userId, Instant now);
}
