package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.application.service.credential.ICurrentPasswordVerifier;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.EmailNotChangedException;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailChangeServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CURRENT_PASSWORD = "the-current-password";
    private static final Email NEW_EMAIL = new Email("ana.new@example.com");

    @Mock
    private ICurrentPasswordVerifier currentPasswordVerifier;
    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPiiHasher piiHasher;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Mock
    private IPasswordResetCodeRepository passwordResetCodeRepository;
    @Captor
    private ArgumentCaptor<User> savedUser;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private EmailChangeService emailChangeService;

    @BeforeEach
    void setUp() {
        this.emailChangeService = new EmailChangeService(this.currentPasswordVerifier, this.userRepository,
            this.piiHasher, this.loginAttemptsRepository, this.passwordResetCodeRepository,
            Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesTheHashOfTheNewEmail() {
        givenAVerifiedUser(user(USER_ID, "email-hash"));

        changeEmail();

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().emailHash()).isEqualTo("new-email-hash");
        assertThat(this.savedUser.getValue().mobileHash()).isEqualTo("mobile-hash");
        assertThat(this.savedUser.getValue().id()).isEqualTo(USER_ID);
    }

    @Test
    void clearsTheFailuresAndDiscardsThePendingResetCodes() {
        givenAVerifiedUser(user(USER_ID, "email-hash"));

        changeEmail();

        assertThat(changedAttempts(LoginAttempts.none().registerFailure(NOW))).isEqualTo(LoginAttempts.none());
        verify(this.passwordResetCodeRepository).discardAllByUserId(USER_ID, NOW);
    }

    @Test
    void addsAnEmailToAnAccountThatOnlyHasAMobile() {
        givenAVerifiedUser(user(USER_ID, null));

        changeEmail();

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().emailHash()).isEqualTo("new-email-hash");
    }

    @Test
    void acceptsTheEmailTheUserAlreadyHas() {
        givenAVerifiedUser(user(USER_ID, "new-email-hash"));
        when(this.userRepository.findByEmailHash("new-email-hash"))
            .thenReturn(Optional.of(user(USER_ID, "new-email-hash")));

        changeEmail();

        verify(this.userRepository).save(any());
    }

    @Test
    void rejectsAnEmailOfAnotherUser() {
        givenAVerifiedUser(user(USER_ID, "email-hash"));
        when(this.userRepository.findByEmailHash("new-email-hash"))
            .thenReturn(Optional.of(user(UUID.randomUUID(), "new-email-hash")));

        assertThatThrownBy(this::changeEmail)
            .isInstanceOf(EmailNotChangedException.class)
            .hasMessage(EErrorMessage.EMAIL_NOT_CHANGED.message());

        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.passwordResetCodeRepository);
    }

    @Test
    void changesNothingWhenTheCurrentPasswordIsNotVerified() {
        when(this.currentPasswordVerifier.verify(USER_ID, CURRENT_PASSWORD))
            .thenThrow(new InvalidCredentialsException());

        assertThatThrownBy(this::changeEmail).isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(this.userRepository, this.piiHasher, this.loginAttemptsRepository,
            this.passwordResetCodeRepository);
    }

    private void givenAVerifiedUser(User stored) {
        when(this.currentPasswordVerifier.verify(USER_ID, CURRENT_PASSWORD)).thenReturn(stored);
        when(this.piiHasher.hash(NEW_EMAIL)).thenReturn("new-email-hash");
    }

    private void changeEmail() {
        this.emailChangeService.changeEmail(USER_ID, CURRENT_PASSWORD, NEW_EMAIL);
    }

    private LoginAttempts changedAttempts(LoginAttempts current) {
        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        return this.attemptsChange.getValue().apply(current);
    }

    private static User user(UUID id, String emailHash) {
        return new User(id, "Ana", "ana", emailHash, "mobile-hash", "password-hash",
            ERole.CLIENT, true, null, NOW);
    }
}
