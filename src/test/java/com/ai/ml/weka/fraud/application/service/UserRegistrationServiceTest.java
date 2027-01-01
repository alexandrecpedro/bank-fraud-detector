package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.IPiiHasher;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserRegistrationServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID REQUESTER_ID = UUID.randomUUID();
    private static final PersonName NAME = new PersonName("Bia");
    private static final Username USERNAME = new Username("bia");
    private static final Email EMAIL = new Email("ana@example.com");
    private static final Mobile MOBILE = new Mobile("11987654321");
    private static final Password PASSWORD = new Password("a-long-password");

    @Mock
    private IUserRepository userRepository;
    @Mock
    private IPasswordHasher passwordHasher;
    @Mock
    private IPiiHasher piiHasher;

    private UserRegistrationService userRegistrationService;

    @BeforeEach
    void setUp() {
        this.userRegistrationService = new UserRegistrationService(this.userRepository, this.passwordHasher, this.piiHasher,
            Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesOnlyHashesOfTheSensitiveData() {
        requesterIs(ERole.ADMIN);
        hashesTheContacts();
        savesTheUser();

        RegisteredUser registered = this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.ADMIN));

        User saved = savedUser();
        assertThat(saved)
            .extracting(User::name, User::username, User::emailHash, User::mobileHash, User::passwordHash,
                User::role, User::active, User::createdBy, User::createdAt)
            .containsExactly(NAME.value(), USERNAME.value(), "email-hash", "mobile-hash", "password-hash",
                ERole.ADMIN, true, REQUESTER_ID, NOW);
        assertThat(registered).isEqualTo(RegisteredUser.from(saved));
    }

    @Test
    void registersAUserWithOnlyAnEmail() {
        requesterIs(ERole.ADMIN);
        when(this.piiHasher.hash(EMAIL)).thenReturn("email-hash");
        savesTheUser();

        this.userRegistrationService.register(REQUESTER_ID, newUser(EMAIL, null, ERole.CLIENT));

        assertThat(savedUser())
            .extracting(User::emailHash, User::mobileHash)
            .containsExactly("email-hash", null);
        verify(this.userRepository, never()).findByMobileHash(any());
    }

    @Test
    void registersAUserWithOnlyAMobile() {
        requesterIs(ERole.ADMIN);
        when(this.piiHasher.hash(MOBILE)).thenReturn("mobile-hash");
        savesTheUser();

        this.userRegistrationService.register(REQUESTER_ID, newUser(null, MOBILE, ERole.CLIENT));

        assertThat(savedUser())
            .extracting(User::emailHash, User::mobileHash)
            .containsExactly(null, "mobile-hash");
        verify(this.userRepository, never()).findByEmailHash(any());
    }

    @Test
    void rejectsAnUnknownRequester() {
        when(this.userRepository.findById(REQUESTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.CLIENT)))
            .isInstanceOf(RoleNotAllowedException.class);
        verify(this.userRepository, never()).save(any());
    }

    @Test
    void rejectsARoleTheRequesterCannotRegister() {
        requesterIs(ERole.CLIENT);

        assertThatThrownBy(() -> this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.ADMIN)))
            .isInstanceOf(RoleNotAllowedException.class);
        verify(this.userRepository, never()).save(any());
    }

    @Test
    void rejectsAUsernameAlreadyRegistered() {
        requesterIs(ERole.ADMIN);
        hashesTheContacts();
        when(this.userRepository.findByUsername(USERNAME.value())).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertRejectedAsDuplicate();
    }

    @Test
    void rejectsAnEmailAlreadyRegistered() {
        requesterIs(ERole.ADMIN);
        hashesTheContacts();
        when(this.userRepository.findByEmailHash("email-hash")).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertRejectedAsDuplicate();
    }

    @Test
    void rejectsAMobileAlreadyRegistered() {
        requesterIs(ERole.ADMIN);
        hashesTheContacts();
        when(this.userRepository.findByMobileHash("mobile-hash")).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertRejectedAsDuplicate();
    }

    @Test
    void registersTheInitialAdminWithoutARequester() {
        hashesTheContacts();
        savesTheUser();

        this.userRegistrationService.registerInitialAdmin(newUser(ERole.ADMIN));

        assertThat(savedUser())
            .extracting(User::username, User::passwordHash, User::role, User::active, User::createdBy)
            .containsExactly(USERNAME.value(), "password-hash", ERole.ADMIN, true, null);
    }

    @Test
    void keepsTheExistingAdministrator() {
        when(this.userRepository.existsActiveByRole(ERole.ADMIN)).thenReturn(true);

        this.userRegistrationService.registerInitialAdmin(newUser(ERole.ADMIN));

        verify(this.userRepository, never()).save(any());
        verifyNoInteractions(this.passwordHasher, this.piiHasher);
    }

    @Test
    void rejectsAnInitialUserThatIsNotAnAdministrator() {
        assertThatThrownBy(() -> this.userRegistrationService.registerInitialAdmin(newUser(ERole.CLIENT)))
            .isInstanceOf(RoleNotAllowedException.class);
        verifyNoInteractions(this.userRepository, this.passwordHasher, this.piiHasher);
    }

    @Test
    void rejectsAnInitialAdminWhoseUsernameIsAlreadyRegistered() {
        hashesTheContacts();
        when(this.userRepository.findByUsername(USERNAME.value())).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertThatThrownBy(() -> this.userRegistrationService.registerInitialAdmin(newUser(ERole.ADMIN)))
            .isInstanceOf(DuplicateUserException.class);
        verify(this.userRepository, never()).save(any());
    }

    private void assertRejectedAsDuplicate() {
        assertThatThrownBy(() -> this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.CLIENT)))
            .isInstanceOf(DuplicateUserException.class);
        verify(this.userRepository, never()).save(any());
    }

    private void requesterIs(ERole role) {
        when(this.userRepository.findById(REQUESTER_ID)).thenReturn(Optional.of(user(role)));
    }

    private void hashesTheContacts() {
        when(this.piiHasher.hash(EMAIL)).thenReturn("email-hash");
        when(this.piiHasher.hash(MOBILE)).thenReturn("mobile-hash");
    }

    private void savesTheUser() {
        when(this.passwordHasher.hash(PASSWORD.value())).thenReturn("password-hash");
        when(this.userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private User savedUser() {
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(this.userRepository).save(saved.capture());
        return saved.getValue();
    }

    private static NewUser newUser(ERole role) {
        return newUser(EMAIL, MOBILE, role);
    }

    private static NewUser newUser(Email email, Mobile mobile, ERole role) {
        return new NewUser(NAME, USERNAME, email, mobile, PASSWORD, role);
    }

    private static User user(ERole role) {
        return new User(REQUESTER_ID, "Ana", "ana", "other-email-hash", "other-mobile-hash", "hash",
            role, true, null, NOW);
    }
}
