package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registered user. Email, mobile and password are only known as hashes.
 * At least one of the email and mobile hashes is required.
 *
 * @param emailHash  null when the user registered only a mobile
 * @param mobileHash null when the user registered only an email
 * @param createdBy  null for the initial administrator
 */
public record User(
    UUID id,
    String name,
    String username,
    String emailHash,
    String mobileHash,
    String passwordHash,
    ERole role,
    boolean active,
    UUID createdBy,
    Instant createdAt) {

    public User {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(createdAt, "createdAt");
        if (emailHash == null && mobileHash == null) {
            throw new InvalidRequestException(EErrorMessage.INVALID_REQUEST.message());
        }
        name = new PersonName(name).value();
        username = new Username(username).value();
    }

    public boolean canCreate(ERole target) {
        return active && role.canCreate(target);
    }

    public User withPasswordHash(String newPasswordHash) {
        return new User(
            id, name, username, emailHash, mobileHash, newPasswordHash, role, active, createdBy, createdAt);
    }

    public User withEmailHash(String newEmailHash) {
        return new User(
            id, name, username, newEmailHash, mobileHash, passwordHash, role, active, createdBy, createdAt);
    }

    @Override
    public String toString() {
        return "User[id=%s, role=%s, active=%s]".formatted(id, role, active);
    }
}
