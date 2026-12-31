package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IAccessTokenVerifier;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AccessTokenAuthenticationServiceTest {
    private static final String ACCESS_TOKEN = "the-access-token";
    private static final AuthenticatedUser USER =
        new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), ERole.CLIENT);

    @Mock
    private IAccessTokenVerifier verifier;
    @Mock
    private ISessionTokenRepository sessionTokenRepository;

    private AccessTokenAuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        this.authenticationService =
            new AccessTokenAuthenticationService(this.verifier, this.sessionTokenRepository);
    }

    @Test
    void acceptsAValidTokenOfAnActiveSession() {
        when(this.verifier.verify(ACCESS_TOKEN)).thenReturn(Optional.of(USER));
        when(this.sessionTokenRepository.isSessionActive(USER.sessionId())).thenReturn(true);

        assertThat(this.authenticationService.authenticate(ACCESS_TOKEN)).contains(USER);
    }

    @Test
    void rejectsAValidTokenOfAnEndedSession() {
        when(this.verifier.verify(ACCESS_TOKEN)).thenReturn(Optional.of(USER));
        when(this.sessionTokenRepository.isSessionActive(USER.sessionId())).thenReturn(false);

        assertThat(this.authenticationService.authenticate(ACCESS_TOKEN)).isEmpty();
    }

    @Test
    void rejectsAnInvalidTokenWithoutLookingForASession() {
        when(this.verifier.verify(ACCESS_TOKEN)).thenReturn(Optional.empty());

        assertThat(this.authenticationService.authenticate(ACCESS_TOKEN)).isEmpty();
        verifyNoInteractions(this.sessionTokenRepository);
    }
}
