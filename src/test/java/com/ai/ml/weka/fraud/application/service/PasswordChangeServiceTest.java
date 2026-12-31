package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.Password;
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
public class PasswordChangeServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CURRENT_PASSWORD = "the-current-password";
    private static final Password NEW_PASSWORD = new Password("a-brand-new-password");

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Mock
    private ISessionTokenRepository sessionTokenRepository;
    @Captor
    private ArgumentCaptor<ApiUser> savedUser;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private PasswordChangeService passwordChangeService;

    @BeforeEach
    void setUp() {
        this.passwordChangeService = new PasswordChangeService(this.userRepository, this.passwordHasher, this.loginAttemptsRepository,
            this.sessionTokenRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesTheHashOfTheNewPassword() {
        givenAnUnlockedUser();
        when(this.passwordHasher.matches(CURRENT_PASSWORD, "password-hash")).thenReturn(true);
        when(this.passwordHasher.hash(NEW_PASSWORD.value())).thenReturn("new-password-hash");

        this.passwordChangeService.changePassword(USER_ID, CURRENT_PASSWORD, NEW_PASSWORD);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().passwordHash()).isEqualTo("new-password-hash");
        assertThat(this.savedUser.getValue().id()).isEqualTo(USER_ID);
    }

    @Test
    void clearsTheFailuresAndEndsEverySession() {
        givenAnUnlockedUser();
        when(this.passwordHasher.matches(CURRENT_PASSWORD, "password-hash")).thenReturn(true);
        when(this.passwordHasher.hash(NEW_PASSWORD.value())).thenReturn("new-password-hash");

        this.passwordChangeService.changePassword(USER_ID, CURRENT_PASSWORD, NEW_PASSWORD);

        assertThat(changedAttempts(LoginAttempts.none().registerFailure(NOW))).isEqualTo(LoginAttempts.none());
        verify(this.sessionTokenRepository).revokeAllByUserId(USER_ID, NOW);
    }

    @Test
    void countsAFailureWhenTheCurrentPasswordIsWrong() {
        givenAnUnlockedUser();
        when(this.passwordHasher.matches("wrong-password", "password-hash")).thenReturn(false);

        assertRejected("wrong-password");

        assertThat(changedAttempts(LoginAttempts.none()))
            .isEqualTo(LoginAttempts.none().registerFailure(NOW));
        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.sessionTokenRepository);
    }

    @Test
    void rejectsALockedUserWithoutCheckingThePassword() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.loginAttemptsRepository.findByUserId(USER_ID))
            .thenReturn(new LoginAttempts(5, NOW.plusSeconds(60)));

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.sessionTokenRepository);
        verify(this.userRepository, never()).save(any());
    }

    @Test
    void rejectsAnInactiveUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(false)));

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository, this.sessionTokenRepository);
    }

    @Test
    void rejectsAnUnknownUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository, this.sessionTokenRepository);
    }

    private void givenAnUnlockedUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(LoginAttempts.none());
    }

    private void assertRejected(String currentPassword) {
        assertThatThrownBy(() -> this.passwordChangeService.changePassword(USER_ID, currentPassword, NEW_PASSWORD))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private LoginAttempts changedAttempts(LoginAttempts current) {
        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        return this.attemptsChange.getValue().apply(current);
    }

    private static ApiUser user(boolean active) {
        return new ApiUser(USER_ID, "Ana", "email-hash", "cpf-hash", "password-hash",
            ERole.CLIENT, active, null, NOW);
    }
}
