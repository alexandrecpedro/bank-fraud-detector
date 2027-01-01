package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordReset;
import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.application.service.credential.IPasswordReplacer;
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
    private final ISecretGenerator secretGenerator;
    private final IPasswordResetCodeRepository resetCodeRepository;
    private final IPasswordResetSender resetSender;
    private final IPasswordReplacer passwordReplacer;
    private final Clock clock;

    public PasswordResetService(
        IUserRepository userRepository,
        IPiiHasher piiHasher,
        ISecretGenerator secretGenerator,
        IPasswordResetCodeRepository resetCodeRepository,
        IPasswordResetSender resetSender,
        IPasswordReplacer passwordReplacer,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.piiHasher = piiHasher;
        this.secretGenerator = secretGenerator;
        this.resetCodeRepository = resetCodeRepository;
        this.resetSender = resetSender;
        this.passwordReplacer = passwordReplacer;
        this.clock = clock;
    }

    @Override
    public void requestReset(Email email) {
        this.userRepository.findByEmailHash(this.piiHasher.hash(email))
            .filter(User::active)
            .ifPresent(user -> this.sendNewCode(user, email));
    }

    @Override
    public void resetPassword(String code, Password newPassword) {
        Instant now = this.clock.instant();
        PasswordResetCode resetCode = this.resetCodeRepository
            .findByCodeHash(this.secretGenerator.hash(code))
            .filter(candidate -> candidate.isUsable(now))
            .orElseThrow(InvalidCredentialsException::new);
        User user = this.userRepository.findById(resetCode.userId())
            .filter(User::active)
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.resetCodeRepository.markUsed(resetCode.id(), now)) {
            throw new InvalidCredentialsException();
        }

        this.passwordReplacer.replace(user, newPassword);
        LOGGER.info("User {} reset the password", user.id());
    }

    private void sendNewCode(User user, Email email) {
        Instant now = this.clock.instant();
        String code = this.secretGenerator.generate();

        this.resetCodeRepository.discardAllByUserId(user.id(), now);
        this.resetCodeRepository.save(new PasswordResetCode(
            UUID.randomUUID(), user.id(), this.secretGenerator.hash(code), now, null));
        this.resetSender.send(email, code);
        LOGGER.info("Password reset code issued to user {}", user.id());
    }
}
