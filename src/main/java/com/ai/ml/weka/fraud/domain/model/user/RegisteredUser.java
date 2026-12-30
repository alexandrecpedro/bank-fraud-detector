package com.ai.ml.weka.fraud.domain.model.user;

import java.time.Instant;
import java.util.UUID;

public record RegisteredUser(UUID id, String name, ERole role, boolean active, Instant createdAt) {

    public static RegisteredUser from(ApiUser user) {
        return new RegisteredUser(user.id(), user.name(), user.role(), user.active(), user.createdAt());
    }
}
