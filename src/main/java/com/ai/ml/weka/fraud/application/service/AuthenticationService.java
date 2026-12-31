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
    private static final String EMAIL_MARKER = "@";

    private final IUserRepository userRepository;
    private final IPiiHasher piiHasher;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ISessionTokenRepository sessionTokenRepository;
    private final IAccessTokenIssuer accessTokenIssuer;
    private final ISecretGenerator refreshTokenGenerator;
    private final Clock clock;

    /** Checked when the user does not exist, so that the response time does not reveal it. */
    private final String unknownUserHash;

    public AuthenticationService(IUserRepository userRepository,
                                 IPiiHasher piiHasher,
                                 IPasswordHasher passwordHasher,
                                 ILoginAttemptsRepository loginAttemptsRepository,
                                 ISessionTokenRepository sessionTokenRepository,
                                 IAccessTokenIssuer accessTokenIssuer,
                                 ISecretGenerator refreshTokenGenerator,
                                 Clock clock) {
        this.userRepository = userRepository;
        this.piiHasher = piiHasher;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.clock = clock;
        this.unknownUserHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    @Override
    public IssuedTokens login(Credentials credentials) {
        Instant now = this.clock.instant();
        Optional<ApiUser> found = findByLogin(credentials.login());
        boolean passwordMatches = this.passwordHasher.matches(
            credentials.password(),
            found.map(ApiUser::passwordHash).orElse(this.unknownUserHash));

        ApiUser user = found
            .filter(ApiUser::active)
            .filter(candidate -> !this.loginAttemptsRepository.findByUserId(candidate.id()).isLocked(now))
            .orElseThrow(InvalidCredentialsException::new);

        if (!passwordMatches) {
            this.loginAttemptsRepository.update(user.id(), attempts -> attempts.registerFailure(now));
            LOGGER.warn("Failed login of user {}", user.id());
            throw new InvalidCredentialsException();
        }

        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        LOGGER.info("User {} logged in", user.id());
        return issueTokens(user, UUID.randomUUID(), now);
    }

    @Override
    public IssuedTokens refresh(String refreshToken) {
        Instant now = this.clock.instant();
        SessionToken current = this.sessionTokenRepository
            .findByRefreshTokenHash(this.refreshTokenGenerator.hash(refreshToken))
            .orElseThrow(InvalidCredentialsException::new);

        if (current.wasReplaced()) {
            throw endReusedSession(current, now);
        }
        if (!current.canBeRefreshed(now)) {
            throw new InvalidCredentialsException();
        }

        ApiUser user = this.userRepository.findById(current.userId())
            .filter(ApiUser::active)
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.sessionTokenRepository.markReplaced(current.id(), now)) {
            throw endReusedSession(current, now);
        }
        return issueTokens(user, current.sessionId(), now);
    }

    @Override
    public void logout(UUID sessionId) {
        this.sessionTokenRepository.revokeSession(sessionId, this.clock.instant());
        LOGGER.info("Session {} ended", sessionId);
    }

    private Optional<ApiUser> findByLogin(String login) {
        try {
            return login.contains(EMAIL_MARKER)
                ? this.userRepository.findByEmailHash(this.piiHasher.hash(new Email(login)))
                : this.userRepository.findByCpfHash(this.piiHasher.hash(new Cpf(login)));
        } catch (InvalidRequestException malformedLogin) {
            return Optional.empty();
        }
    }

    private InvalidCredentialsException endReusedSession(SessionToken token, Instant now) {
        this.sessionTokenRepository.revokeSession(token.sessionId(), now);
        LOGGER.warn("Refresh token reused, session {} of user {} ended", token.sessionId(), token.userId());
        return new InvalidCredentialsException();
    }

    private IssuedTokens issueTokens(ApiUser user, UUID sessionId, Instant now) {
        String refreshToken = this.refreshTokenGenerator.generate();
        SessionToken session = new SessionToken(
            UUID.randomUUID(),
            sessionId,
            user.id(),
            this.refreshTokenGenerator.hash(refreshToken),
            now,
            null,
            null);
        this.sessionTokenRepository.save(session);

        String accessToken = this.accessTokenIssuer.issue(
            user, sessionId, session.issuedAt(), session.accessExpiresAt());
        return new IssuedTokens(
            accessToken, session.accessExpiresAt(), refreshToken, session.refreshExpiresAt());
    }
}
