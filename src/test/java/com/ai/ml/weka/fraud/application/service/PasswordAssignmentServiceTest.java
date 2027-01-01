package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.application.service.credential.IPasswordReplacer;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
    private IPasswordReplacer passwordReplacer;

    private PasswordAssignmentService passwordAssignmentService;

    @BeforeEach
    void setUp() {
        this.passwordAssignmentService = new PasswordAssignmentService(this.userRepository, this.passwordReplacer);
    }

    @Test
    void replacesThePasswordOfTheUser() {
        User target = givenAnAdminAndAUserWithoutEmail();

        assign(TARGET_USERNAME);

        verify(this.passwordReplacer).replace(target, NEW_PASSWORD);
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

    private User givenAnAdminAndAUserWithoutEmail() {
        User target = user(TARGET_ID, TARGET_USERNAME, null, ERole.CLIENT, true);
        when(this.userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin("email-hash")));
        when(this.userRepository.findByUsername(TARGET_USERNAME)).thenReturn(Optional.of(target));
        return target;
    }

    private void assign(String username) {
        this.passwordAssignmentService.assignPassword(ADMIN_ID, username, NEW_PASSWORD);
    }

    private void assertRejected(String username) {
        assertThatThrownBy(() -> assign(username))
            .isInstanceOf(RoleNotAllowedException.class)
            .hasMessage(EErrorMessage.OPERATION_NOT_ALLOWED.message());
        verifyNoInteractions(this.passwordReplacer);
    }

    private static User admin(String emailHash) {
        return user(ADMIN_ID, "ana", emailHash, ERole.ADMIN, true);
    }

    private static User user(UUID id, String username, String emailHash, ERole role, boolean active) {
        return new User(id, "Ana", username, emailHash, "mobile-hash", "password-hash", role, active, null, NOW);
    }
}
