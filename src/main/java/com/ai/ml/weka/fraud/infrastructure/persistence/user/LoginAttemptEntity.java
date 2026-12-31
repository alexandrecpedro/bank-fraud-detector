package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "login_attempt")
public class LoginAttemptEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false)
    private int failures;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    protected LoginAttemptEntity() {
    }

    static LoginAttemptEntity fromDomain(UUID userId, LoginAttempts attempts) {
        LoginAttemptEntity entity = new LoginAttemptEntity();
        entity.userId = userId;
        entity.failures = attempts.failures();
        entity.lockedUntil = attempts.lockedUntil();
        return entity;
    }

    LoginAttempts toDomain() {
        return new LoginAttempts(failures, lockedUntil);
    }
}
