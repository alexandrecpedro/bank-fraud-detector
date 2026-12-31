package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class ApiUserTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final UUID ID = UUID.randomUUID();

    @Test
    void stripsTheNameAndAcceptsTheMaximumLength() {
        assertThat(user("  Ana  ", ERole.CLIENT, true).name()).isEqualTo("Ana");
        assertThat(user("a".repeat(120), ERole.CLIENT, true).name()).hasSize(120);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void rejectsAMissingName(String name) {
        assertThatThrownBy(() -> user(name, ERole.CLIENT, true))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Invalid name");
    }

    @Test
    void rejectsANameThatIsTooLong() {
        String name = "a".repeat(121);

        assertThatThrownBy(() -> user(name, ERole.CLIENT, true))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Invalid name");
    }

    @Test
    void letsAnActiveUserRegisterOnlyTheRolesItsRoleAllows() {
        ApiUser admin = user("Ana", ERole.ADMIN, true);
        ApiUser client = user("Bia", ERole.CLIENT, true);

        assertThat(admin.canCreate(ERole.ADMIN)).isTrue();
        assertThat(admin.canCreate(ERole.CLIENT)).isTrue();
        assertThat(client.canCreate(ERole.CLIENT)).isTrue();
        assertThat(client.canCreate(ERole.ADMIN)).isFalse();
    }

    @Test
    void doesNotLetAnInactiveUserRegisterAnyone() {
        ApiUser admin = user("Ana", ERole.ADMIN, false);

        assertThat(admin.canCreate(ERole.CLIENT)).isFalse();
    }

    @Test
    void changesOnlyThePasswordHash() {
        ApiUser original = user("Ana", ERole.CLIENT, true);

        ApiUser changed = original.withPasswordHash("new-password-hash");

        assertThat(changed.passwordHash()).isEqualTo("new-password-hash");
        assertThat(changed).usingRecursiveComparison()
            .ignoringFields("passwordHash")
            .isEqualTo(original);
    }

    @Test
    void neverExposesHashesOrTheNameAsText() {
        assertThat(user("Ana", ERole.CLIENT, true))
            .hasToString("ApiUser[id=" + ID + ", role=CLIENT, active=true]");
    }

    @Test
    void requiresTheIdentificationEmailPasswordRoleAndCreationInstant() {
        assertThatNullPointerException()
            .isThrownBy(() -> new ApiUser(null, "Ana", "email", null, "password", ERole.CLIENT, true, null, CREATED_AT))
            .withMessage("id");
        assertThatNullPointerException()
            .isThrownBy(() -> new ApiUser(ID, "Ana", null, null, "password", ERole.CLIENT, true, null, CREATED_AT))
            .withMessage("emailHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new ApiUser(ID, "Ana", "email", null, null, ERole.CLIENT, true, null, CREATED_AT))
            .withMessage("passwordHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new ApiUser(ID, "Ana", "email", null, "password", null, true, null, CREATED_AT))
            .withMessage("role");
        assertThatNullPointerException()
            .isThrownBy(() -> new ApiUser(ID, "Ana", "email", null, "password", ERole.CLIENT, true, null, null))
            .withMessage("createdAt");
    }

    private static ApiUser user(String name, ERole role, boolean active) {
        return new ApiUser(ID, name, "email-hash", "cpf-hash", "password-hash", role, active, null, CREATED_AT);
    }
}
