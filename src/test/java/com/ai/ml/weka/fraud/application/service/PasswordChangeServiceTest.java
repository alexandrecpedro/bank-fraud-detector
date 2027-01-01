package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.service.credential.ICurrentPasswordVerifier;
import com.ai.ml.weka.fraud.application.service.credential.IPasswordReplacer;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PasswordChangeServiceTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CURRENT_PASSWORD = "the-current-password";
    private static final Password NEW_PASSWORD = new Password("a-brand-new-password");

    @Mock
    private ICurrentPasswordVerifier currentPasswordVerifier;
    @Mock
    private IPasswordReplacer passwordReplacer;

    private PasswordChangeService passwordChangeService;

    @BeforeEach
    void setUp() {
        this.passwordChangeService = new PasswordChangeService(this.currentPasswordVerifier, this.passwordReplacer);
    }

    @Test
    void replacesThePasswordAfterConfirmingTheCurrentOne() {
        User user = user();
        when(this.currentPasswordVerifier.verify(USER_ID, CURRENT_PASSWORD)).thenReturn(user);

        this.passwordChangeService.changePassword(USER_ID, CURRENT_PASSWORD, NEW_PASSWORD);

        InOrder order = inOrder(this.currentPasswordVerifier, this.passwordReplacer);
        order.verify(this.currentPasswordVerifier).verify(USER_ID, CURRENT_PASSWORD);
        order.verify(this.passwordReplacer).replace(user, NEW_PASSWORD);
    }

    @Test
    void keepsThePasswordWhenTheCurrentOneIsRejected() {
        when(this.currentPasswordVerifier.verify(USER_ID, CURRENT_PASSWORD))
            .thenThrow(new InvalidCredentialsException());

        assertThatThrownBy(() ->
            this.passwordChangeService.changePassword(USER_ID, CURRENT_PASSWORD, NEW_PASSWORD))
            .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(this.passwordReplacer);
    }

    private static User user() {
        return new User(USER_ID, "Ana", "ana", "email-hash", "mobile-hash", "password-hash", ERole.CLIENT, true,
            null, Instant.parse("2026-01-01T10:00:00Z"));
    }
}
