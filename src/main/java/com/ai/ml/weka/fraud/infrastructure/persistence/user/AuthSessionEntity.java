package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.SessionToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_session")
public class AuthSessionEntity {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected AuthSessionEntity() {
    }

    static AuthSessionEntity fromDomain(SessionToken token) {
        AuthSessionEntity entity = new AuthSessionEntity();
        entity.id = token.sessionId();
        entity.userId = token.userId();
        entity.revokedAt = token.revokedAt();
        return entity;
    }

    UUID id() {
        return id;
    }

    UUID userId() {
        return userId;
    }

    Instant revokedAt() {
        return revokedAt;
    }
}
