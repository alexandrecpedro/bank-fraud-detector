package com.ai.ml.weka.fraud.domain.model.user;

import java.util.Objects;
import java.util.UUID;

/**
 * Who is making a request, as proven by a valid access token.
 *
 * @param userId    the authenticated user
 * @param sessionId session the token belongs to, needed to log out
 * @param role      what the user is allowed to do
 */
public record AuthenticatedUser(UUID userId, UUID sessionId, ERole role) {

    public AuthenticatedUser {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(role, "role");
    }
}
