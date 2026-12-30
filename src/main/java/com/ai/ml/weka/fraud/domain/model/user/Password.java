package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.nio.charset.StandardCharsets;

/** A new password chosen by a user, before it is hashed. */
public record Password(String value) {

    private static final int MIN_LENGTH = 12;
    private static final int MAX_BYTES = 72; // bounds the cost of hashing untrusted input

    public Password {
        if (value == null || value.isBlank() || value.length() < MIN_LENGTH
            || value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new InvalidRequestException("Password must have at least 12 characters and at most 72 bytes!");
        }
    }

    @Override
    public String toString() {
        return "Password[***]";
    }
}
