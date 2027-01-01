package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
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
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CurrentPasswordVerifierTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CURRENT_PASSWORD = "the-current-password";
    private static final String WRONG_PASSWORD = "wrong-password";
    private static final String PASSWORD_HASH = "password-hash";

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private CurrentPasswordVerifier currentPasswordVerifier;

    @BeforeEach
    void setUp() {
        this.currentPasswordVerifier = new CurrentPasswordVerifier(this.userRepository, this.passwordHasher,
            this.loginAttemptsRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void returnsTheUserWhenThePasswordMatches() {
        User user = user(true);
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(LoginAttempts.none());
        when(this.passwordHasher.matches(CURRENT_PASSWORD, PASSWORD_HASH)).thenReturn(true);

        assertThat(this.currentPasswordVerifier.verify(USER_ID, CURRENT_PASSWORD)).isEqualTo(user);
        verifyNoMoreInteractions(this.loginAttemptsRepository);
    }

    @Test
    void countsAFailureWhenThePasswordIsWrong() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(LoginAttempts.none());
        when(this.passwordHasher.matches(WRONG_PASSWORD, PASSWORD_HASH)).thenReturn(false);

        assertRejected(WRONG_PASSWORD);

        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        assertThat(this.attemptsChange.getValue().apply(LoginAttempts.none()))
            .isEqualTo(LoginAttempts.none().registerFailure(NOW));
    }

    @Test
    void rejectsALockedUserWithoutCheckingThePassword() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.loginAttemptsRepository.findByUserId(USER_ID)).thenReturn(lockedAttempts());

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher);
    }

    @Test
    void rejectsAnInactiveUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(false)));

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository);
    }

    @Test
    void rejectsAnUnknownUser() {
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertRejected(CURRENT_PASSWORD);

        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository);
    }

    private void assertRejected(String password) {
        assertThatThrownBy(() -> this.currentPasswordVerifier.verify(USER_ID, password))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private static LoginAttempts lockedAttempts() {
        return Stream.iterate(LoginAttempts.none(), attempts -> attempts.registerFailure(NOW))
            .filter(attempts -> attempts.isLocked(NOW))
            .findFirst()
            .orElseThrow();
    }

    private static User user(boolean active) {
        return new User(USER_ID, "Ana", "ana", "email-hash", "mobile-hash", PASSWORD_HASH, ERole.CLIENT, active,
            null, NOW);
    }
}
