package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PasswordAssignmentServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID TARGET_ID = UUID.randomUUID();
    private static final String TARGET_USERNAME = "bob";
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
    private ArgumentCaptor<User> savedUser;
    @Captor
    private ArgumentCaptor<UnaryOperator<LoginAttempts>> attemptsChange;

    private PasswordAssignmentService passwordAssignmentService;

    @BeforeEach
    void setUp() {
        this.passwordAssignmentService = new PasswordAssignmentService(this.userRepository, this.passwordHasher,
            this.loginAttemptsRepository, this.sessionTokenRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesTheHashOfTheNewPassword() {
        givenAnAdminAndAUserWithoutEmail();

        assign(TARGET_USERNAME);

        verify(this.userRepository).save(this.savedUser.capture());
        assertThat(this.savedUser.getValue().passwordHash()).isEqualTo("new-password-hash");
        assertThat(this.savedUser.getValue().id()).isEqualTo(TARGET_ID);
    }

    @Test
    void clearsTheFailuresAndEndsEverySessionOfTheUser() {
        givenAnAdminAndAUserWithoutEmail();

        assign(TARGET_USERNAME);

        verify(this.loginAttemptsRepository).update(eq(TARGET_ID), this.attemptsChange.capture());
        assertThat(this.attemptsChange.getValue().apply(LoginAttempts.none().registerFailure(NOW)))
            .isEqualTo(LoginAttempts.none());
        verify(this.sessionTokenRepository).revokeAllByUserId(TARGET_ID, NOW);
    }

    @Test
    void findsTheUserWhateverTheCaseOfTheUsername() {
        givenAnAdminAndAUserWithoutEmail();

        assign("BOB");

        verify(this.userRepository).findByUsername(TARGET_USERNAME);
    }

    @Test
    void rejectsAnUnknownActor() {
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.empty());

        assertRejected(TARGET_USERNAME);

        verify(this.userRepository, never()).findByUsername(any());
    }

    @ParameterizedTest
    @MethodSource("actorsWithoutPermission")
    void rejectsAnActorThatIsNotAnActiveAdmin(User actor) {
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(actor));

        assertRejected(TARGET_USERNAME);

        verify(this.userRepository, never()).findByUsername(any());
    }

    @Test
    void rejectsAnUnknownUsername() {
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin("email-hash")));
        when(this.userRepository.findByUsername(TARGET_USERNAME)).thenReturn(Optional.empty());

        assertRejected(TARGET_USERNAME);
    }

    @ParameterizedTest
    @MethodSource("targetsThatCannotBeChanged")
    void rejectsATargetThatCannotReceiveAPassword(User target) {
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin("email-hash")));
        when(this.userRepository.findByUsername(TARGET_USERNAME)).thenReturn(Optional.of(target));

        assertRejected(TARGET_USERNAME);
    }

    @Test
    void rejectsTheAccountOfTheAdminHimself() {
        User admin = admin(null);
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(this.userRepository.findByUsername(admin.username())).thenReturn(Optional.of(admin));

        assertRejected(admin.username());
    }

    private static Stream<Named<User>> actorsWithoutPermission() {
        return Stream.of(
            Named.of("inactive admin", user(ADMIN_ID, "ana", "email-hash", ERole.ADMIN, false)),
            Named.of("client", user(ADMIN_ID, "ana", "email-hash", ERole.CLIENT, true)));
    }

    private static Stream<Named<User>> targetsThatCannotBeChanged() {
        return Stream.of(
            Named.of("inactive", user(TARGET_ID, TARGET_USERNAME, null, ERole.CLIENT, false)),
            Named.of("with email", user(TARGET_ID, TARGET_USERNAME, "email-hash", ERole.CLIENT, true)));
    }

    private void givenAnAdminAndAUserWithoutEmail() {
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin("email-hash")));
        when(this.userRepository.findByUsername(TARGET_USERNAME))
            .thenReturn(Optional.of(user(TARGET_ID, TARGET_USERNAME, null, ERole.CLIENT, true)));
        when(this.passwordHasher.hash(NEW_PASSWORD.value())).thenReturn("new-password-hash");
    }

    private void assign(String username) {
        this.passwordAssignmentService.assignPassword(ADMIN_ID, username, NEW_PASSWORD);
    }

    private void assertRejected(String username) {
        assertThatThrownBy(() -> assign(username))
            .isInstanceOf(RoleNotAllowedException.class)
            .hasMessage(EErrorMessage.OPERATION_NOT_ALLOWED.message());
        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.passwordHasher, this.loginAttemptsRepository, this.sessionTokenRepository);
    }

    private static User admin(String emailHash) {
        return user(ADMIN_ID, "ana", emailHash, ERole.ADMIN, true);
    }

    private static User user(UUID id, String username, String emailHash, ERole role, boolean active) {
        return new User(id, "Ana", username, emailHash, "mobile-hash", "password-hash", role, active, null, NOW);
    }
}
