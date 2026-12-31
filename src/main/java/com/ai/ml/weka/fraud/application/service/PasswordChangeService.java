package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordChange;
import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class PasswordChangeService implements IPasswordChange {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordChangeService.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ISessionTokenRepository sessionTokenRepository;
    private final Clock clock;

    public PasswordChangeService(IUserRepository userRepository,
                                 IPasswordHasher passwordHasher,
                                 ILoginAttemptsRepository loginAttemptsRepository,
                                 ISessionTokenRepository sessionTokenRepository,
                                 Clock clock) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.clock = clock;
    }

    @Override
    public void changePassword(UUID userId, String currentPassword, Password newPassword) {
        Instant now = this.clock.instant();
        ApiUser user = this.userRepository.findById(userId)
            .filter(ApiUser::active)
            .filter(candidate -> !this.loginAttemptsRepository.findByUserId(candidate.id()).isLocked(now))
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.passwordHasher.matches(currentPassword, user.passwordHash())) {
            this.loginAttemptsRepository.update(user.id(), attempts -> attempts.registerFailure(now));
            LOGGER.warn("Failed password change of user {}", user.id());
            throw new InvalidCredentialsException();
        }

        this.userRepository.save(user.withPasswordHash(this.passwordHasher.hash(newPassword.value())));
        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        this.sessionTokenRepository.revokeAllByUserId(user.id(), now);
        LOGGER.info("User {} changed the password", user.id());
    }
}
