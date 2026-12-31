package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.application.port.out.IAccessTokenVerifier;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** A valid token is not enough: its session must still be active, so logout takes effect at once. */
@Service
public class AccessTokenAuthenticationService implements IAccessTokenAuthentication {

    private final IAccessTokenVerifier verifier;
    private final ISessionTokenRepository sessions;

    public AccessTokenAuthenticationService(IAccessTokenVerifier verifier, ISessionTokenRepository sessions) {
        this.verifier = verifier;
        this.sessions = sessions;
    }

    @Override
    public Optional<AuthenticatedUser> authenticate(String accessToken) {
        return verifier.verify(accessToken)
            .filter(user -> sessions.isSessionActive(user.sessionId()));
    }
}
