package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "email_hash", nullable = false)
    private String emailHash;

    @Column(name = "cpf_hash")
    private String cpfHash;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ERole role;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserEntity() {
    }

    static UserEntity fromDomain(User user) {
        UserEntity entity = new UserEntity();
        entity.id = user.id();
        entity.name = user.name();
        entity.emailHash = user.emailHash();
        entity.cpfHash = user.cpfHash();
        entity.passwordHash = user.passwordHash();
        entity.role = user.role();
        entity.active = user.active();
        entity.createdBy = user.createdBy();
        entity.createdAt = user.createdAt();
        return entity;
    }

    User toDomain() {
        return new User(
            id, name, emailHash, cpfHash, passwordHash, role, active, createdBy, createdAt);
    }
}
