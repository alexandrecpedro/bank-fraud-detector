package com.ai.ml.weka.fraud.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class Argon2PasswordHasherTest {
    /** Size of api_user.password_hash (V7). */
    private static final int PASSWORD_HASH_COLUMN_LENGTH = 100;

    private final Argon2PasswordHasher hasher = new Argon2PasswordHasher();
    private final String password = UUID.randomUUID().toString();

    @Test
    void hashesWithArgon2idAndTheExpectedCost() {
        assertThat(hasher.hash(password))
            .startsWith("$argon2id$v=19$m=19456,t=2,p=1$")
            .doesNotContain(password)
            .hasSizeLessThanOrEqualTo(PASSWORD_HASH_COLUMN_LENGTH);
    }

    @Test
    void saltsEveryHash() {
        assertThat(hasher.hash(password)).isNotEqualTo(hasher.hash(password));
    }

    @Test
    void matchesOnlyTheOriginalPassword() {
        String hash = hasher.hash(password);

        assertThat(hasher.matches(password, hash)).isTrue();
        assertThat(hasher.matches(UUID.randomUUID().toString(), hash)).isFalse();
    }
}
