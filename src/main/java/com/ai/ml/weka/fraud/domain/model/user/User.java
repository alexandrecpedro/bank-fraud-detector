package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registered user. Email, CPF and password are only known as hashes.
 *
 * @param cpfHash   null for the initial administrator, who has no CPF
 * @param createdBy null for the initial administrator
 */
public record User(
    UUID id,
    String name,
    String emailHash,
    String cpfHash,
    String passwordHash,
    ERole role,
    boolean active,
    UUID createdBy,
    Instant createdAt) {

    public User {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(emailHash, "emailHash");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(createdAt, "createdAt");
        name = new PersonName(name).value();
    }

    public boolean canCreate(ERole target) {
        return active && role.canCreate(target);
    }

    public User withPasswordHash(String newPasswordHash) {
        return new User(
            id, name, emailHash, cpfHash, newPasswordHash, role, active, createdBy, createdAt);
    }

    @Override
    public String toString() {
        return "User[id=%s, role=%s, active=%s]".formatted(id, role, active);
    }
}
