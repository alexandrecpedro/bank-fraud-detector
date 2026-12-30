package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.ApiUser;

import java.time.Instant;
import java.util.UUID;

/** Issues the signed access token (JWT) of a session. */
public interface IAccessTokenIssuer {

    /**
     * @param user      owner of the token; only the id and the role go into it, never personal data
     * @param sessionId session the token belongs to, checked on each request
     */
    String issue(ApiUser user, UUID sessionId, Instant issuedAt, Instant expiresAt);
}
