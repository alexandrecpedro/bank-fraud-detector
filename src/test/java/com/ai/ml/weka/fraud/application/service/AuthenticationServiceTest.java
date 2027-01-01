package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthenticationServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REFRESH_LIFETIME = Duration.ofHours(4);
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID TOKEN_ID = UUID.randomUUID();
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final String USERNAME = "ana";
    private static final String PASSWORD = "a-long-password";

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Mock
    private ILoginRateLimiter loginRateLimiter;
    @Mock
    private ISessionTokenRepository sessionTokenRepository;
    @Mock
    private IAccessTokenIssuer accessTokenIssuer;
    @Mock
    private ISecretGenerator secretGenerator;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;
    @Captor
    private ArgumentCaptor<SessionToken> savedToken;

    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        when(this.passwordHasher.hash(anyString())).thenReturn("unknown-user-hash");
        this.authenticationService = new AuthenticationService(this.userRepository, this.passwordHasher,
            this.loginAttemptsRepository, this.loginRateLimiter, this.sessionTokenRepository,
            this.accessTokenIssuer, this.secretGenerator, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void loginIssuesTokensStoringOnlyTheRefreshTokenHash() {
        withinRateLimit(USERNAME);
        usernameBelongsTo(user(true));
        passwordIs(true);
        attemptsAre(LoginAttempts.none());
        issuesSecrets();

        IssuedTokens tokens = this.authenticationService.login(new Credentials(USERNAME, PASSWORD));

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        assertThat(tokens.accessExpiresAt()).isEqualTo(NOW.plus(ACCESS_LIFETIME));
        assertThat(tokens.refreshToken()).isEqualTo("new-refresh");
        assertThat(tokens.refreshExpiresAt()).isEqualTo(NOW.plus(REFRESH_LIFETIME));
        verify(this.sessionTokenRepository).save(this.savedToken.capture());
        assertThat(this.savedToken.getValue())
            .extracting(SessionToken::userId, SessionToken::refreshTokenHash, SessionToken::issuedAt)
            .containsExactly(USER_ID, "new-refresh-hash", NOW);
        assertThat(changedAttempts(new LoginAttempts(3, null))).isEqualTo(LoginAttempts.none());
    }

    @Test
    void loginIgnoresTheCaseOfTheUsername() {
        withinRateLimit("ANA");
        usernameBelongsTo(user(true));
        passwordIs(true);
        attemptsAre(LoginAttempts.none());
        issuesSecrets();

        IssuedTokens tokens = this.authenticationService.login(new Credentials("ANA", PASSWORD));

        assertThat(tokens.accessToken()).isEqualTo("access-token");
    }

    @Test
    void loginOverTheRateLimitIsRejectedBeforeAnyLookupOrHashing() {
        when(this.loginRateLimiter.tryAcquire(USERNAME)).thenReturn(false);

        rejectsLogin(USERNAME);

        verify(this.passwordHasher, never()).matches(any(), any());
        verifyNoInteractions(this.userRepository, this.loginAttemptsRepository,
            this.sessionTokenRepository, this.accessTokenIssuer);
    }

    @Test
    void wrongPasswordCountsAFailure() {
        withinRateLimit(USERNAME);
        usernameBelongsTo(user(true));
        passwordIs(false);
        attemptsAre(LoginAttempts.none());

        rejectsLogin(USERNAME);

        assertThat(changedAttempts(LoginAttempts.none()).failures()).isEqualTo(1);
        verifyNoInteractions(this.sessionTokenRepository, this.accessTokenIssuer);
    }

    @Test
    void unknownUserStillHasAPasswordVerified() {
        withinRateLimit(USERNAME);

        rejectsLogin(USERNAME);

        verify(this.passwordHasher).matches(PASSWORD, "unknown-user-hash");
    }

    @Test
    void malformedLoginIsRejectedAsUnknown() {
        withinRateLimit("not a username");

        rejectsLogin("not a username");

        verify(this.passwordHasher).matches(PASSWORD, "unknown-user-hash");
        verifyNoInteractions(this.userRepository);
    }

    @Test
    void lockedUserCannotLogInEvenWithTheRightPassword() {
        withinRateLimit(USERNAME);
        usernameBelongsTo(user(true));
        passwordIs(true);
        attemptsAre(new LoginAttempts(5, NOW.plusSeconds(60)));

        rejectsLogin(USERNAME);

        verifyNoInteractions(this.sessionTokenRepository, this.accessTokenIssuer);
    }

    @Test
    void inactiveUserCannotLogIn() {
        withinRateLimit(USERNAME);
        usernameBelongsTo(user(false));
        passwordIs(true);

        rejectsLogin(USERNAME);

        verifyNoInteractions(this.sessionTokenRepository, this.accessTokenIssuer);
    }

    @Test
    void refreshRenewsOnlyTheAccessToken() {
        Instant loggedInAt = NOW.minus(Duration.ofHours(1));
        refreshTokenIs(token(loggedInAt, null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        issuesAccessToken();

        IssuedTokens tokens = this.authenticationService.refresh("old-refresh");

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        assertThat(tokens.accessExpiresAt()).isEqualTo(NOW.plus(ACCESS_LIFETIME));
        assertThat(tokens.refreshToken()).isEqualTo("old-refresh");
        assertThat(tokens.refreshExpiresAt()).isEqualTo(loggedInAt.plus(REFRESH_LIFETIME));
        verify(this.sessionTokenRepository, never()).save(any());
    }

    @Test
    void renewedAccessTokenDoesNotOutliveTheRefreshToken() {
        Duration remaining = Duration.ofMinutes(5);
        refreshTokenIs(token(NOW.minus(REFRESH_LIFETIME).plus(remaining), null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        issuesAccessToken();

        IssuedTokens tokens = this.authenticationService.refresh("old-refresh");

        assertThat(tokens.accessExpiresAt()).isEqualTo(NOW.plus(remaining));
    }

    @Test
    void refreshRejectsAnUnknownToken() {
        when(this.secretGenerator.hash("old-refresh")).thenReturn("old-refresh-hash");

        rejectsRefresh();

        verifyNoInteractions(this.accessTokenIssuer);
    }

    @Test
    void expiredRefreshTokenIsRejected() {
        refreshTokenIs(token(NOW.minus(REFRESH_LIFETIME), null));

        rejectsRefresh();

        verifyNoInteractions(this.accessTokenIssuer);
    }

    @Test
    void loggedOutSessionCannotBeRefreshed() {
        refreshTokenIs(token(NOW.minusSeconds(60), NOW.minusSeconds(30)));

        rejectsRefresh();

        verifyNoInteractions(this.accessTokenIssuer);
    }

    @Test
    void inactiveUserCannotRefresh() {
        refreshTokenIs(token(NOW.minusSeconds(60), null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(false)));

        rejectsRefresh();

        verifyNoInteractions(this.accessTokenIssuer);
    }

    @Test
    void logoutRevokesTheSession() {
        this.authenticationService.logout(SESSION_ID);

        verify(this.sessionTokenRepository).revokeSession(SESSION_ID, NOW);
    }

    private void withinRateLimit(String login) {
        when(this.loginRateLimiter.tryAcquire(login)).thenReturn(true);
    }

    private void usernameBelongsTo(User user) {
        when(this.userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
    }

    private void passwordIs(boolean correct) {
        when(this.passwordHasher.matches(PASSWORD, "password-hash")).thenReturn(correct);
    }

    private void attemptsAre(LoginAttempts attempts) {
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(attempts);
    }

    private void refreshTokenIs(SessionToken token) {
        when(this.secretGenerator.hash("old-refresh")).thenReturn("old-refresh-hash");
        when(this.sessionTokenRepository.findByRefreshTokenHash("old-refresh-hash"))
            .thenReturn(Optional.of(token));
    }

    private void issuesSecrets() {
        when(this.secretGenerator.generate()).thenReturn("new-refresh");
        when(this.secretGenerator.hash("new-refresh")).thenReturn("new-refresh-hash");
        issuesAccessToken();
    }

    private void issuesAccessToken() {
        when(this.accessTokenIssuer.issue(any(), any(), eq(NOW), any())).thenReturn("access-token");
    }

    private LoginAttempts changedAttempts(LoginAttempts current) {
        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        return this.attemptsChange.getValue().apply(current);
    }

    private void rejectsLogin(String login) {
        assertThatThrownBy(() -> this.authenticationService.login(new Credentials(login, PASSWORD)))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private void rejectsRefresh() {
        assertThatThrownBy(() -> this.authenticationService.refresh("old-refresh"))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private static User user(boolean active) {
        return new User(USER_ID, "Ana", USERNAME, "email-hash", "mobile-hash", "password-hash",
            ERole.CLIENT, active, null, NOW);
    }

    private static SessionToken token(Instant issuedAt, Instant revokedAt) {
        return new SessionToken(TOKEN_ID, SESSION_ID, USER_ID, "old-refresh-hash", issuedAt, revokedAt);
    }
}
