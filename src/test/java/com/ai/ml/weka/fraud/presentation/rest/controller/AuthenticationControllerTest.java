package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.Credentials;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class AuthenticationControllerTest {
    private static final String LOGIN_PATH = AuthenticationController.PATH + AuthenticationController.LOGIN;
    private static final String REFRESH_PATH = AuthenticationController.PATH + AuthenticationController.REFRESH;
    private static final String LOGOUT_PATH = AuthenticationController.PATH + AuthenticationController.LOGOUT;

    private static final String USERNAME = "maria.silva";
    private static final String PASSWORD = "dummy-password";
    private static final String ACCESS_TOKEN = "dummy-access-token";
    private static final String REFRESH_TOKEN = "dummy-refresh-token";
    private static final Instant ACCESS_EXPIRES_AT = Instant.parse("2027-01-01T12:15:00Z");
    private static final Instant REFRESH_EXPIRES_AT = Instant.parse("2027-01-01T16:00:00Z");

    private static final String LOGIN_BODY = """
        {"username": "%s", "password": "%s"}
        """;
    private static final String REFRESH_BODY = """
        {"refreshToken": "%s"}
        """;

    private final IAuthentication authentication = mock(IAuthentication.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new AuthenticationController(this.authentication))
        .setControllerAdvice(new ApiExceptionHandler())
        .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
        .build();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsTheTokensOfANewSession() throws Exception {
        when(this.authentication.login(new Credentials(USERNAME, PASSWORD))).thenReturn(issuedTokens());

        expectIssuedTokens(postJson(LOGIN_PATH, LOGIN_BODY.formatted(USERNAME, PASSWORD)));
    }

    @Test
    void rejectsWrongCredentials() throws Exception {
        when(this.authentication.login(new Credentials(USERNAME, PASSWORD)))
            .thenThrow(new InvalidCredentialsException());

        postJson(LOGIN_PATH, LOGIN_BODY.formatted(USERNAME, PASSWORD))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.INVALID_CREDENTIALS.message()));
    }

    @Test
    void rejectsBlankCredentials() throws Exception {
        postJson(LOGIN_PATH, LOGIN_BODY.formatted(" ", " "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.INVALID_REQUEST.message()));

        verifyNoInteractions(this.authentication);
    }

    @Test
    void returnsTheTokensOfARenewedSession() throws Exception {
        when(this.authentication.refresh(REFRESH_TOKEN)).thenReturn(issuedTokens());

        expectIssuedTokens(postJson(REFRESH_PATH, REFRESH_BODY.formatted(REFRESH_TOKEN)));
    }

    @Test
    void rejectsAnInvalidRefreshToken() throws Exception {
        when(this.authentication.refresh(REFRESH_TOKEN)).thenThrow(new InvalidCredentialsException());

        postJson(REFRESH_PATH, REFRESH_BODY.formatted(REFRESH_TOKEN))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.INVALID_CREDENTIALS.message()));
    }

    @Test
    void endsTheSessionOfTheAuthenticatedUser() throws Exception {
        AuthenticatedUser user = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), ERole.CLIENT);
        SecurityContextHolder.getContext()
            .setAuthentication(new PreAuthenticatedAuthenticationToken(user, null, List.of()));

        this.mockMvc.perform(post(LOGOUT_PATH))
            .andExpect(status().isNoContent());

        verify(this.authentication).logout(user.sessionId());
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return this.mockMvc.perform(post(path)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }

    private static void expectIssuedTokens(ResultActions result) throws Exception {
        result.andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.accessToken").value(ACCESS_TOKEN))
            .andExpect(jsonPath("$.accessExpiresAt").value(ACCESS_EXPIRES_AT.toString()))
            .andExpect(jsonPath("$.refreshToken").value(REFRESH_TOKEN))
            .andExpect(jsonPath("$.refreshExpiresAt").value(REFRESH_EXPIRES_AT.toString()));
    }

    private static IssuedTokens issuedTokens() {
        return new IssuedTokens(ACCESS_TOKEN, ACCESS_EXPIRES_AT, REFRESH_TOKEN, REFRESH_EXPIRES_AT);
    }
}
