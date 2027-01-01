package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.Password;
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
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PasswordReplacerTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final Password NEW_PASSWORD = new Password("a-brand-new-password");
    private static final String NEW_PASSWORD_HASH = "new-password-hash";

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private ILoginAttemptsRepository loginAttemptsRepository;
    @Mock
    private ISessionTokenRepository sessionTokenRepository;
    @Captor
    private ArgumentCaptor<User> savedUser;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private PasswordReplacer passwordReplacer;

    @BeforeEach
    void setUp() {
        this.passwordReplacer = new PasswordReplacer(this.userRepository, this.passwordHasher,
            this.loginAttemptsRepository, this.sessionTokenRepository, Clock.fixed(NOW, ZoneOffset.UTC));
        when(this.passwordHasher.hash(NEW_PASSWORD.value())).thenReturn(NEW_PASSWORD_HASH);
    }

    @Test
    void storesTheHashOfTheNewPassword() {
        User user = user();

        this.passwordReplacer.replace(user, NEW_PASSWORD);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue()).isEqualTo(user.withPasswordHash(NEW_PASSWORD_HASH));
    }

    @Test
    void clearsTheFailedAttempts() {
        this.passwordReplacer.replace(user(), NEW_PASSWORD);

        verify(this.loginAttemptsRepository).update(eq(USER_ID), this.attemptsChange.capture());
        assertThat(this.attemptsChange.getValue().apply(LoginAttempts.none().registerFailure(NOW)))
            .isEqualTo(LoginAttempts.none());
    }

    @Test
    void endsEverySessionOfTheUser() {
        this.passwordReplacer.replace(user(), NEW_PASSWORD);

        verify(this.sessionTokenRepository).revokeAllByUserId(USER_ID, NOW);
    }

    private static User user() {
        return new User(USER_ID, "Ana", "ana", "email-hash", "mobile-hash", "old-password-hash", ERole.CLIENT, true,
            null, NOW);
    }
}
