package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IEmailChange;
import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.application.service.credential.ICurrentPasswordVerifier;
import com.ai.ml.weka.fraud.domain.exception.EmailNotChangedException;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class EmailChangeService implements IEmailChange {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailChangeService.class);

    private final ICurrentPasswordVerifier currentPasswordVerifier;
    private final IUserRepository userRepository;
    private final IPiiHasher piiHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final IPasswordResetCodeRepository passwordResetCodeRepository;
    private final Clock clock;

    public EmailChangeService(
        ICurrentPasswordVerifier currentPasswordVerifier,
        IUserRepository userRepository,
        IPiiHasher piiHasher,
        ILoginAttemptsRepository loginAttemptsRepository,
        IPasswordResetCodeRepository passwordResetCodeRepository,
        Clock clock
    ) {
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.userRepository = userRepository;
        this.piiHasher = piiHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.passwordResetCodeRepository = passwordResetCodeRepository;
        this.clock = clock;
    }

    @Override
    public void changeEmail(UUID userId, String currentPassword, Email newEmail) {
        User user = this.currentPasswordVerifier.verify(userId, currentPassword);

        String emailHash = this.piiHasher.hash(newEmail);
        rejectEmailOfAnotherUser(emailHash, user.id());

        this.userRepository.save(user.withEmailHash(emailHash));
        this.passwordResetCodeRepository.discardAllByUserId(user.id(), this.clock.instant());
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
