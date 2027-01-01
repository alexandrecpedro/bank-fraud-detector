package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class RegisteredUserTest {
    @Test
    void exposesOnlyTheNonSensitiveDataOfTheUser() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");
        User user = new User(id, "Ana", "ana", "email-hash", "mobile-hash", "password-hash",
            ERole.CLIENT, true, UUID.randomUUID(), createdAt);

        assertThat(RegisteredUser.from(user))
            .isEqualTo(new RegisteredUser(id, "Ana", ERole.CLIENT, true, createdAt));
    }
}
