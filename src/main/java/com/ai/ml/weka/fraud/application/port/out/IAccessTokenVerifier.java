package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;

import java.util.Optional;

/** Checks the signature and the expiry of an access token (JWT). It does not check the session. */
public interface IAccessTokenVerifier {

    /**
     * @param accessToken raw token received in the request
     * @return who the token identifies, or empty if it is malformed, forged or expired
     */
    Optional<AuthenticatedUser> verify(String accessToken);
}
