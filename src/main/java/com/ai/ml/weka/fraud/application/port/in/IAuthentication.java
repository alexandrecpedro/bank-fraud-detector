package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.Credentials;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;

public interface IAuthentication {

    /**
     * Opens a session for a user who proves who they are.
     *
     * @param credentials email or CPF, and password
     * @return the tokens of the new session
     * @throws InvalidCredentialsException if the authentication fails, whatever the reason
     */
    IssuedTokens login(Credentials credentials);
}
