package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordReset;
import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class PasswordResetService implements IPasswordReset {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordResetService.class);

    private final IUserRepository userRepository;
    private final IPiiHasher piiHasher;
    private final IPasswordHasher passwordHasher;
    private final ISecretGenerator secretGenerator;
    private final IPasswordResetCodeRepository resetCodeRepository;
    private final IPasswordResetSender resetSender;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ISessionTokenRepository sessionTokenRepository;
    private final Clock clock;

    public PasswordResetService(IUserRepository userRepository,
                                IPiiHasher piiHasher,
                                IPasswordHasher passwordHasher,
                                ISecretGenerator secretGenerator,
                                IPasswordResetCodeRepository resetCodeRepository,
                                IPasswordResetSender resetSender,
                                ILoginAttemptsRepository loginAttemptsRepository,
                                ISessionTokenRepository sessionTokenRepository,
                                Clock clock) {
        this.userRepository = userRepository;
        this.piiHasher = piiHasher;
        this.passwordHasher = passwordHasher;
        this.secretGenerator = secretGenerator;
        this.resetCodeRepository = resetCodeRepository;
        this.resetSender = resetSender;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.clock = clock;
    }

    @Override
    public void requestReset(Email email) {
        this.userRepository.findByEmailHash(this.piiHasher.hash(email))
            .filter(ApiUser::active)
            .ifPresent(user -> this.sendNewCode(user, email));
    }

    @Override
    public void resetPassword(String code, Password newPassword) {
        Instant now = this.clock.instant();
        PasswordResetCode resetCode = this.resetCodeRepository
            .findByCodeHash(this.secretGenerator.hash(code))
            .filter(candidate -> candidate.isUsable(now))
            .orElseThrow(InvalidCredentialsException::new);
        ApiUser user = this.userRepository.findById(resetCode.userId())
            .filter(ApiUser::active)
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.resetCodeRepository.markUsed(resetCode.id(), now)) {
            throw new InvalidCredentialsException();
        }

        this.userRepository.save(user.withPasswordHash(this.passwordHasher.hash(newPassword.value())));
        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        this.sessionTokenRepository.revokeAllByUserId(user.id(), now);
        LOGGER.info("User {} reset the password", user.id());
    }

    private void sendNewCode(ApiUser user, Email email) {
        Instant now = this.clock.instant();
        String code = this.secretGenerator.generate();

        this.resetCodeRepository.discardAllByUserId(user.id(), now);
        this.resetCodeRepository.save(new PasswordResetCode(
            UUID.randomUUID(), user.id(), this.secretGenerator.hash(code), now, null));
        this.resetSender.send(email, code);
        LOGGER.info("Password reset code issued to user {}", user.id());
    }
}
