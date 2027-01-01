package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IEmailChange;
import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.domain.exception.EmailNotChangedException;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class EmailChangeService implements IEmailChange {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailChangeService.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final IPiiHasher piiHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final IPasswordResetCodeRepository passwordResetCodeRepository;
    private final Clock clock;

    public EmailChangeService(
        IUserRepository userRepository,
        IPasswordHasher passwordHasher,
        IPiiHasher piiHasher,
        ILoginAttemptsRepository loginAttemptsRepository,
        IPasswordResetCodeRepository passwordResetCodeRepository,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.piiHasher = piiHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.passwordResetCodeRepository = passwordResetCodeRepository;
        this.clock = clock;
    }

    @Override
    public void changeEmail(UUID userId, String currentPassword, Email newEmail) {
        Instant now = this.clock.instant();
        User user = this.userRepository.findById(userId)
            .filter(User::active)
            .filter(candidate -> !this.loginAttemptsRepository.findByUserId(candidate.id()).isLocked(now))
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.passwordHasher.matches(currentPassword, user.passwordHash())) {
            this.loginAttemptsRepository.update(user.id(), attempts -> attempts.registerFailure(now));
            LOGGER.warn("Failed email change of user {}", user.id());
            throw new InvalidCredentialsException();
        }

        String emailHash = this.piiHasher.hash(newEmail);
        rejectEmailOfAnotherUser(emailHash, user.id());

        this.userRepository.save(user.withEmailHash(emailHash));
        this.passwordResetCodeRepository.discardAllByUserId(user.id(), now);
        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        LOGGER.info("User {} changed the email", user.id());
    }

    private void rejectEmailOfAnotherUser(String emailHash, UUID userId) {
        this.userRepository.findByEmailHash(emailHash)
            .filter(owner -> !owner.id().equals(userId))
            .ifPresent(owner -> {
                throw new EmailNotChangedException();
            });
    }
}
