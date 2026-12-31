package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;

import java.util.Optional;

/** Authenticates each request made with an access token. */
public interface IAccessTokenAuthentication {

    /**
     * @param accessToken raw token received in the request
     * @return who is making the request, or empty if the token is invalid or expired,
     *         or if its session has ended
     */
    Optional<AuthenticatedUser> authenticate(String accessToken);
}
