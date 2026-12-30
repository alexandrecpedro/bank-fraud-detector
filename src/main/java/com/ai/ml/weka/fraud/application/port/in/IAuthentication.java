package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.Credentials;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;

import java.util.UUID;

public interface IAuthentication {

    /**
     * Opens a session for a user who proves who they are.
     *
     * @param credentials email or CPF, and password
     * @return the tokens of the new session
     * @throws InvalidCredentialsException if the authentication fails, whatever the reason
     */
    IssuedTokens login(Credentials credentials);

    /**
     * Exchanges a refresh token for new tokens of the same session. Each refresh token
     * works only once: presenting a used one again ends the session.
     *
     * @param refreshToken the raw token received at login or at the last refresh
     * @return the new tokens
     * @throws InvalidCredentialsException if the token is unknown, expired, used or revoked,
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
