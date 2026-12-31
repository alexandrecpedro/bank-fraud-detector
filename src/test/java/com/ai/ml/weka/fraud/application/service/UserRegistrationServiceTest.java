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
    private static final Email EMAIL = new Email("ana@example.com");
    private static final Cpf CPF = new Cpf("52998224725");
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
        hashesTheIdentification();
        when(this.passwordHasher.hash(PASSWORD.value())).thenReturn("password-hash");
        when(this.userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RegisteredUser registered = this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.ADMIN));

        ArgumentCaptor<ApiUser> saved = ArgumentCaptor.forClass(ApiUser.class);
        verify(this.userRepository).save(saved.capture());
        assertThat(saved.getValue())
            .extracting(ApiUser::emailHash, ApiUser::cpfHash, ApiUser::passwordHash,
                ApiUser::role, ApiUser::active, ApiUser::createdBy, ApiUser::createdAt)
            .containsExactly("email-hash", "cpf-hash", "password-hash",
                ERole.ADMIN, true, REQUESTER_ID, NOW);
        assertThat(registered).isEqualTo(RegisteredUser.from(saved.getValue()));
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
    void rejectsAnEmailAlreadyRegistered() {
        requesterIs(ERole.ADMIN);
        hashesTheIdentification();
        when(this.userRepository.findByEmailHash("email-hash")).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertThatThrownBy(() -> this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.CLIENT)))
            .isInstanceOf(DuplicateUserException.class);
        verify(this.userRepository, never()).save(any());
    }

    @Test
    void rejectsACpfAlreadyRegistered() {
        requesterIs(ERole.ADMIN);
        hashesTheIdentification();
        when(this.userRepository.findByCpfHash("cpf-hash")).thenReturn(Optional.of(user(ERole.CLIENT)));

        assertThatThrownBy(() -> this.userRegistrationService.register(REQUESTER_ID, newUser(ERole.CLIENT)))
            .isInstanceOf(DuplicateUserException.class);
        verify(this.userRepository, never()).save(any());
    }

    private void requesterIs(ERole role) {
        when(this.userRepository.findById(REQUESTER_ID)).thenReturn(Optional.of(user(role)));
    }

    private void hashesTheIdentification() {
        when(this.piiHasher.hash(EMAIL)).thenReturn("email-hash");
        when(this.piiHasher.hash(CPF)).thenReturn("cpf-hash");
    }

    private static NewUser newUser(ERole role) {
        return new NewUser("Bia", EMAIL, CPF, PASSWORD, role);
    }

    private static ApiUser user(ERole role) {
        return new ApiUser(REQUESTER_ID, "Ana", "other-email-hash", "other-cpf-hash", "hash",
            role, true, null, NOW);
    }
}
