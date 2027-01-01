package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class UserTest {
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
            .hasMessage(EErrorMessage.INVALID_NAME.message());
    }

    @Test
    void rejectsANameThatIsTooLong() {
        String name = "a".repeat(121);

        assertThatThrownBy(() -> user(name, ERole.CLIENT, true))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_NAME.message());
    }

    @Test
    void keepsTheUsernameInLowerCase() {
        User user = new User(ID, "Ana", "Ana.Silva", "email-hash", null, "password-hash",
            ERole.CLIENT, true, null, CREATED_AT);

        assertThat(user.username()).isEqualTo("ana.silva");
    }

    @Test
    void rejectsAnInvalidUsername() {
        assertThatThrownBy(() -> new User(ID, "Ana", "a b", "email-hash", null, "password-hash",
            ERole.CLIENT, true, null, CREATED_AT))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_USERNAME.message());
    }

    @Test
    void acceptsASingleContact() {
        assertThat(userWithContacts("email-hash", null).mobileHash()).isNull();
        assertThat(userWithContacts(null, "mobile-hash").emailHash()).isNull();
    }

    @Test
    void requiresAtLeastOneContact() {
        assertThatThrownBy(() -> userWithContacts(null, null))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_REQUEST.message());
    }

    @Test
    void letsAnActiveUserRegisterOnlyTheRolesItsRoleAllows() {
        User admin = user("Ana", ERole.ADMIN, true);
        User client = user("Bia", ERole.CLIENT, true);

        assertThat(admin.canCreate(ERole.ADMIN)).isTrue();
        assertThat(admin.canCreate(ERole.CLIENT)).isTrue();
        assertThat(client.canCreate(ERole.CLIENT)).isTrue();
        assertThat(client.canCreate(ERole.ADMIN)).isFalse();
    }

    @Test
    void doesNotLetAnInactiveUserRegisterAnyone() {
        User admin = user("Ana", ERole.ADMIN, false);

        assertThat(admin.canCreate(ERole.CLIENT)).isFalse();
    }

    @Test
    void changesOnlyThePasswordHash() {
        User original = user("Ana", ERole.CLIENT, true);

        User changed = original.withPasswordHash("new-password-hash");

        assertThat(changed.passwordHash()).isEqualTo("new-password-hash");
        assertThat(changed).usingRecursiveComparison()
            .ignoringFields("passwordHash")
            .isEqualTo(original);
    }

    @Test
    void changesOnlyTheEmailHash() {
        User original = user("Ana", ERole.CLIENT, true);

        User changed = original.withEmailHash("new-email-hash");

        assertThat(changed.emailHash()).isEqualTo("new-email-hash");
        assertThat(changed).usingRecursiveComparison()
            .ignoringFields("emailHash")
            .isEqualTo(original);
    }

    @Test
    void addsAnEmailToAMobileOnlyUser() {
        User changed = userWithContacts(null, "mobile-hash").withEmailHash("new-email-hash");

        assertThat(changed.emailHash()).isEqualTo("new-email-hash");
        assertThat(changed.mobileHash()).isEqualTo("mobile-hash");
    }

    @Test
    void neverExposesHashesOrTheNameAsText() {
        assertThat(user("Ana", ERole.CLIENT, true))
            .hasToString("User[id=" + ID + ", role=CLIENT, active=true]");
    }

    @Test
    void requiresTheIdentificationPasswordRoleAndCreationInstant() {
        assertThatNullPointerException()
            .isThrownBy(() -> new User(null, "Ana", "ana", "email", null, "password", ERole.CLIENT, true, null, CREATED_AT))
            .withMessage("id");
        assertThatNullPointerException()
            .isThrownBy(() -> new User(ID, "Ana", "ana", "email", null, null, ERole.CLIENT, true, null, CREATED_AT))
            .withMessage("passwordHash");
        assertThatNullPointerException()
            .isThrownBy(() -> new User(ID, "Ana", "ana", "email", null, "password", null, true, null, CREATED_AT))
            .withMessage("role");
        assertThatNullPointerException()
            .isThrownBy(() -> new User(ID, "Ana", "ana", "email", null, "password", ERole.CLIENT, true, null, null))
            .withMessage("createdAt");
    }

    private static User user(String name, ERole role, boolean active) {
        return new User(ID, name, "ana", "email-hash", "mobile-hash", "password-hash", role, active, null, CREATED_AT);
    }

    private static User userWithContacts(String emailHash, String mobileHash) {
        return new User(ID, "Ana", "ana", emailHash, mobileHash, "password-hash", ERole.CLIENT, true, null, CREATED_AT);
    }
}
