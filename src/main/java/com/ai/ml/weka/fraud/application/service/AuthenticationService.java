package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthenticationService implements IAuthentication {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthenticationService.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ILoginRateLimiter loginRateLimiter;
    private final ISessionTokenRepository sessionTokenRepository;
    private final IAccessTokenIssuer accessTokenIssuer;
    private final ISecretGenerator refreshTokenGenerator;
    private final Clock clock;

    /** Checked when the user does not exist, so that the response time does not reveal it. */
    private final String unknownUserHash;

    public AuthenticationService(
        IUserRepository userRepository,
        IPasswordHasher passwordHasher,
        ILoginAttemptsRepository loginAttemptsRepository,
        ILoginRateLimiter loginRateLimiter,
        ISessionTokenRepository sessionTokenRepository,
        IAccessTokenIssuer accessTokenIssuer,
        ISecretGenerator refreshTokenGenerator,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.loginRateLimiter = loginRateLimiter;
        this.sessionTokenRepository = sessionTokenRepository;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.clock = clock;
        this.unknownUserHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    @Override
    public IssuedTokens login(Credentials credentials) {
        requireWithinRateLimit(credentials.login());

        Instant now = this.clock.instant();
        Optional<User> found = findByLogin(credentials.login());
        boolean passwordMatches = this.passwordHasher.matches(
            credentials.password(),
            found.map(User::passwordHash).orElse(this.unknownUserHash));

        User user = found
            .filter(User::active)
            .filter(candidate -> !this.loginAttemptsRepository.findByUserId(candidate.id()).isLocked(now))
            .orElseThrow(InvalidCredentialsException::new);

        if (!passwordMatches) {
            this.loginAttemptsRepository.update(user.id(), attempts -> attempts.registerFailure(now));
            LOGGER.warn("Failed login of user {}", user.id());
            throw new InvalidCredentialsException();
        }

        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        LOGGER.info("User {} logged in", user.id());
        return openSession(user, now);
    }

    @Override
    public IssuedTokens refresh(String refreshToken) {
        Instant now = this.clock.instant();
        SessionToken session = this.sessionTokenRepository
            .findByRefreshTokenHash(this.refreshTokenGenerator.hash(refreshToken))
            .filter(token -> token.canBeRefreshed(now))
            .orElseThrow(InvalidCredentialsException::new);

        User user = this.userRepository.findById(session.userId())
            .filter(User::active)
            .orElseThrow(InvalidCredentialsException::new);

        return issueTokens(user, session, refreshToken, now);
    }

    @Override
    public void logout(UUID sessionId) {
        this.sessionTokenRepository.revokeSession(sessionId, this.clock.instant());
        LOGGER.info("Session {} ended", sessionId);
    }

    /** Runs before any lookup or hashing, so that refused attempts stay cheap. */
    private void requireWithinRateLimit(String login) {
        if (!this.loginRateLimiter.tryAcquire(login)) {
            LOGGER.warn("Login rate limit exceeded");
            throw new InvalidCredentialsException();
        }
    }

    private Optional<User> findByLogin(String login) {
        try {
            return this.userRepository.findByUsername(new Username(login).value());
        } catch (InvalidRequestException malformedLogin) {
            return Optional.empty();
        }
    }

    private IssuedTokens openSession(User user, Instant now) {
        String refreshToken = this.refreshTokenGenerator.generate();
        SessionToken session = new SessionToken(
            UUID.randomUUID(),
            UUID.randomUUID(),
            user.id(),
            this.refreshTokenGenerator.hash(refreshToken),
            now,
            null);
        this.sessionTokenRepository.save(session);
        return issueTokens(user, session, refreshToken, now);
    }

    private IssuedTokens issueTokens(User user, SessionToken session, String refreshToken, Instant now) {
        Instant accessExpiresAt = session.accessExpiresAt(now);
        String accessToken = this.accessTokenIssuer.issue(user, session.sessionId(), now, accessExpiresAt);
        return new IssuedTokens(accessToken, accessExpiresAt, refreshToken, session.refreshExpiresAt());
    }
}
