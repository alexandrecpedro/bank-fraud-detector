package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.PasswordResetCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "password_reset_code")
public class PasswordResetCodeEntity {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "code_hash", nullable = false, updatable = false)
    private String codeHash;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected PasswordResetCodeEntity() {
    }

    static PasswordResetCodeEntity fromDomain(PasswordResetCode code) {
        PasswordResetCodeEntity entity = new PasswordResetCodeEntity();
        entity.id = code.id();
        entity.userId = code.userId();
        entity.codeHash = code.codeHash();
        entity.issuedAt = code.issuedAt();
        entity.usedAt = code.usedAt();
        return entity;
    }

    PasswordResetCode toDomain() {
        return new PasswordResetCode(id, userId, codeHash, issuedAt, usedAt);
    }
}
