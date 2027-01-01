package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.Credentials;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;

import java.util.UUID;

public interface IAuthentication {

    /**
     * Opens a session for a user who proves who they are.
     *
     * @param credentials username and password
     * @return the tokens of the new session
     * @throws InvalidCredentialsException if the authentication fails, whatever the reason
     */
    IssuedTokens login(Credentials credentials);

    /**
     * Issues a new access token for the session of a refresh token. The refresh token
     * stays the same until it expires or the user logs out.
     *
     * @param refreshToken the raw token received at login
     * @return the new access token along with the same refresh token
     * @throws InvalidCredentialsException if the token is unknown, expired or revoked,
     *                                     or if the user is no longer active
     */
    IssuedTokens refresh(String refreshToken);

    /**
     * Ends a session: its refresh and access tokens stop working.
     * Ending a session that has already ended has no effect.
     *
     * @param sessionId session of the authenticated request
     */
    void logout(UUID sessionId);
}
