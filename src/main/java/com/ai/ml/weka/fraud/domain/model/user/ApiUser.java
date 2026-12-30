package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registered user. Email, CPF and password are only known as hashes.
 *
 * @param cpfHash   null for the initial administrator, who has no CPF
 * @param createdBy null for the initial administrator
 */
public record ApiUser(
    UUID id,
    String name,
    String emailHash,
    String cpfHash,
    String passwordHash,
    ERole role,
    boolean active,
    UUID createdBy,
    Instant createdAt) {

    private static final int MAX_NAME_LENGTH = 120;

    public ApiUser {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(emailHash, "emailHash");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(createdAt, "createdAt");
        name = name == null ? "" : name.strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new InvalidRequestException("Invalid name");
        }
    }

    public boolean canCreate(ERole target) {
        return active && role.canCreate(target);
    }

    public ApiUser withPasswordHash(String newPasswordHash) {
        return new ApiUser(
            id, name, emailHash, cpfHash, newPasswordHash, role, active, createdBy, createdAt);
    }

    @Override
    public String toString() {
        return "ApiUser[id=%s, role=%s, active=%s]".formatted(id, role, active);
    }
}
