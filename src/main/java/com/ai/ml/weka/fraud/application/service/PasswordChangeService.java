package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordChange;
import com.ai.ml.weka.fraud.application.service.credential.ICurrentPasswordVerifier;
import com.ai.ml.weka.fraud.application.service.credential.IPasswordReplacer;
import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PasswordChangeService implements IPasswordChange {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordChangeService.class);

    private final ICurrentPasswordVerifier currentPasswordVerifier;
    private final IPasswordReplacer passwordReplacer;

    public PasswordChangeService(
        ICurrentPasswordVerifier currentPasswordVerifier,
        IPasswordReplacer passwordReplacer
    ) {
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.passwordReplacer = passwordReplacer;
    }

    @Override
    public void changePassword(UUID userId, String currentPassword, Password newPassword) {
        User user = this.currentPasswordVerifier.verify(userId, currentPassword);
        this.passwordReplacer.replace(user, newPassword);
        LOGGER.info("User {} changed the password", user.id());
    }
}
