package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Instant;
import java.util.Objects;

/**
 * Tokens handed to the client after authentication. This is the only moment
 * their raw values exist outside the client: only their hashes are stored.
 */
public record IssuedTokens(
    String accessToken,
    Instant accessExpiresAt,
    String refreshToken,
    Instant refreshExpiresAt) {

    public IssuedTokens {
        Objects.requireNonNull(accessToken, "accessToken");
        Objects.requireNonNull(accessExpiresAt, "accessExpiresAt");
        Objects.requireNonNull(refreshToken, "refreshToken");
        Objects.requireNonNull(refreshExpiresAt, "refreshExpiresAt");
    }

    @Override
    public String toString() {
        return "IssuedTokens[***]";
    }
}
