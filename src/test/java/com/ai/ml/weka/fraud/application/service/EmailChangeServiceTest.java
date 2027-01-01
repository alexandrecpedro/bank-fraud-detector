package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.*;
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
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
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
        this.emailChangeService = new EmailChangeService(this.userRepository, this.passwordHasher, this.piiHasher,
            this.loginAttemptsRepository, this.passwordResetCodeRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesTheHashOfTheNewEmail() {
        givenAnUnlockedUser(user(USER_ID, "email-hash", true));
        givenTheRightPassword();

        changeEmail(CURRENT_PASSWORD);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().emailHash()).isEqualTo("new-email-hash");
        assertThat(this.savedUser.getValue().mobileHash()).isEqualTo("mobile-hash");
        assertThat(this.savedUser.getValue().id()).isEqualTo(USER_ID);
    }

    @Test
    void clearsTheFailuresAndDiscardsThePendingResetCodes() {
        givenAnUnlockedUser(user(USER_ID, "email-hash", true));
        givenTheRightPassword();

        changeEmail(CURRENT_PASSWORD);

        assertThat(changedAttempts(LoginAttempts.none().registerFailure(NOW))).isEqualTo(LoginAttempts.none());
        verify(this.passwordResetCodeRepository).discardAllByUserId(USER_ID, NOW);
    }

    @Test
    void addsAnEmailToAnAccountThatOnlyHasAMobile() {
        givenAnUnlockedUser(user(USER_ID, null, true));
        givenTheRightPassword();

        changeEmail(CURRENT_PASSWORD);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().emailHash()).isEqualTo("new-email-hash");
    }

    @Test
    void acceptsTheEmailTheUserAlreadyHas() {
        givenAnUnlockedUser(user(USER_ID, "new-email-hash", true));
        givenTheRightPassword();
        when(this.userRepository.findByEmailHash("new-email-hash"))
            .thenReturn(Optional.of(user(USER_ID, "new-email-hash", true)));

        changeEmail(CURRENT_PASSWORD);

        verify(this.userRepository).save(any());
    }

    @Test
    void rejectsAnEmailOfAnotherUser() {
        givenAnUnlockedUser(user(USER_ID, "email-hash", true));
        givenTheRightPassword();
        when(this.userRepository.findByEmailHash("new-email-hash"))
            .thenReturn(Optional.of(user(UUID.randomUUID(), "new-email-hash", true)));

        assertThatThrownBy(() -> changeEmail(CURRENT_PASSWORD))
            .isInstanceOf(EmailNotChangedException.class)
            .hasMessage(EErrorMessage.EMAIL_NOT_CHANGED.message());

        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.passwordResetCodeRepository);
    }

    @Test
    void countsAFailureWhenTheCurrentPasswordIsWrong() {
        givenAnUnlockedUser(user(USER_ID, "email-hash", true));
        when(this.passwordHasher.matches("wrong-password", "password-hash")).thenReturn(false);

        assertRejected("wrong-password");

        assertThat(changedAttempts(LoginAttempts.none()))
            .isEqualTo(LoginAttempts.none().registerFailure(NOW));
        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.piiHasher, this.passwordResetCodeRepository);
    }

    @Test
    void rejectsALockedUserWithoutCheckingThePassword() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "email-hash", true)));
        when(this.loginAttemptsRepository.findByUserId(USER_ID))
            .thenReturn(new LoginAttempts(5, NOW.plusSeconds(60)));

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.piiHasher, this.passwordResetCodeRepository);
        verify(this.userRepository, never()).save(any());
    }

    @Test
    void rejectsAnInactiveUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "email-hash", false)));

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.piiHasher, this.loginAttemptsRepository,
            this.passwordResetCodeRepository);
    }

    @Test
    void rejectsAnUnknownUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.piiHasher, this.loginAttemptsRepository,
            this.passwordResetCodeRepository);
    }

    private void givenAnUnlockedUser(User stored) {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(stored));
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(LoginAttempts.none());
    }

    private void givenTheRightPassword() {
        when(this.passwordHasher.matches(CURRENT_PASSWORD, "password-hash")).thenReturn(true);
        when(this.piiHasher.hash(NEW_EMAIL)).thenReturn("new-email-hash");
    }

    private void changeEmail(String currentPassword) {
        this.emailChangeService.changeEmail(USER_ID, currentPassword, NEW_EMAIL);
    }

    private void assertRejected(String currentPassword) {
        assertThatThrownBy(() -> changeEmail(currentPassword))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private LoginAttempts changedAttempts(LoginAttempts current) {
        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        return this.attemptsChange.getValue().apply(current);
    }

    private static User user(UUID id, String emailHash, boolean active) {
        return new User(id, "Ana", "ana", emailHash, "mobile-hash", "password-hash",
            ERole.CLIENT, active, null, NOW);
    }
}
