package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.*;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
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
public class PasswordResetServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CODE_ID = UUID.randomUUID();
    private static final Email EMAIL = new Email("ana@example.com");
    private static final String CODE = "reset-code";
    private static final String CODE_HASH = "reset-code-hash";
    private static final Password NEW_PASSWORD = new Password("a-brand-new-password");

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPiiHasher piiHasher;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private ISecretGenerator secretGenerator;
    @Mock
    private IPasswordResetCodeRepository passwordResetCodeRepository;
    @Mock
    private IPasswordResetSender passwordResetSender;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Mock
    private ISessionTokenRepository sessionTokenRepository;
    @Captor
    private ArgumentCaptor<PasswordResetCode> savedCode;
    @Captor
    private ArgumentCaptor<ApiUser> savedUser;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        this.passwordResetService = new PasswordResetService(this.userRepository, this.piiHasher, this.passwordHasher, this.secretGenerator,
            this.passwordResetCodeRepository, this.passwordResetSender, this.loginAttemptsRepository, this.sessionTokenRepository,
            Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void sendsTheCodeAndStoresOnlyItsHash() {
        givenTheEmailBelongsTo(user(true));
        when(this.secretGenerator.generate()).thenReturn(CODE);
        when(this.secretGenerator.hash(CODE)).thenReturn(CODE_HASH);

        this.passwordResetService.requestReset(EMAIL);

        InOrder order = inOrder(this.passwordResetCodeRepository, this.passwordResetSender);
        order.verify(this.passwordResetCodeRepository).discardAllByUserId(USER_ID, NOW);
        order.verify(this.passwordResetCodeRepository).save(this.savedCode.capture());
        order.verify(this.passwordResetSender).send(EMAIL, CODE);
        assertThat(this.savedCode.getValue().userId()).isEqualTo(USER_ID);
        assertThat(this.savedCode.getValue().codeHash()).isEqualTo(CODE_HASH);
        assertThat(this.savedCode.getValue().isUsable(NOW)).isTrue();
    }

    @Test
    void ignoresAnUnknownEmail() {
        when(this.piiHasher.hash(EMAIL)).thenReturn("email-hash");
        when(this.userRepository.findByEmailHash("email-hash")).thenReturn(Optional.empty());

        this.passwordResetService.requestReset(EMAIL);

        verifyNoInteractions(this.secretGenerator, this.passwordResetCodeRepository, this.passwordResetSender);
    }

    @Test
    void ignoresAnInactiveUser() {
        givenTheEmailBelongsTo(user(false));

        this.passwordResetService.requestReset(EMAIL);

        verifyNoInteractions(this.secretGenerator, this.passwordResetCodeRepository, this.passwordResetSender);
    }

    @Test
    void storesTheNewPasswordAndEndsEverySession() {
        givenAStoredCode(code(NOW, null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.passwordResetCodeRepository.markUsed(CODE_ID, NOW)).thenReturn(true);
        when(this.passwordHasher.hash(NEW_PASSWORD.value())).thenReturn("new-password-hash");

        this.passwordResetService.resetPassword(CODE, NEW_PASSWORD);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().passwordHash()).isEqualTo("new-password-hash");
        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        assertThat(this.attemptsChange.getValue().apply(LoginAttempts.none().registerFailure(NOW)))
            .isEqualTo(LoginAttempts.none());
        verify(this.sessionTokenRepository).revokeAllByUserId(USER_ID, NOW);
    }

    @Test
    void rejectsAnUnknownCode() {
        when(this.secretGenerator.hash(CODE)).thenReturn(CODE_HASH);
        when(this.passwordResetCodeRepository.findByCodeHash(CODE_HASH)).thenReturn(Optional.empty());

        assertRejected();

        verifyNoInteractions(this.userRepository);
    }

    @Test
    void rejectsAnExpiredCode() {
        givenAStoredCode(code(NOW.minus(Duration.ofMinutes(30)), null));

        assertRejected();

        verifyNoInteractions(this.userRepository);
    }

    @Test
    void rejectsAUsedCode() {
        givenAStoredCode(code(NOW, NOW));

        assertRejected();

        verifyNoInteractions(this.userRepository);
    }

    @Test
    void rejectsTheCodeOfAnInactiveUser() {
        givenAStoredCode(code(NOW, null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(false)));

        assertRejected();

        verify(this.passwordResetCodeRepository, never()).markUsed(any(), any());
        assertNothingChanged();
    }

    @Test
    void rejectsACodeConsumedByAConcurrentRequest() {
        givenAStoredCode(code(NOW, null));
        when(this.userRepository.findById(USER_ID)).thenReturn(Optional.of(user(true)));
        when(this.passwordResetCodeRepository.markUsed(CODE_ID, NOW)).thenReturn(false);

        assertRejected();

        assertNothingChanged();
    }

    private void givenTheEmailBelongsTo(ApiUser user) {
        when(this.piiHasher.hash(EMAIL)).thenReturn("email-hash");
        when(this.userRepository.findByEmailHash("email-hash")).thenReturn(Optional.of(user));
    }

    private void givenAStoredCode(PasswordResetCode resetCode) {
        when(this.secretGenerator.hash(CODE)).thenReturn(CODE_HASH);
        when(this.passwordResetCodeRepository.findByCodeHash(CODE_HASH)).thenReturn(Optional.of(resetCode));
    }

    private void assertRejected() {
        assertThatThrownBy(() -> this.passwordResetService.resetPassword(CODE, NEW_PASSWORD))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private void assertNothingChanged() {
        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository, this.sessionTokenRepository);
    }

    private static PasswordResetCode code(Instant issuedAt, Instant usedAt) {
        return new PasswordResetCode(CODE_ID, USER_ID, CODE_HASH, issuedAt, usedAt);
    }

    private static ApiUser user(boolean active) {
        return new ApiUser(USER_ID, "Ana", "email-hash", "cpf-hash", "password-hash",
            ERole.CLIENT, active, null, NOW);
    }
}
