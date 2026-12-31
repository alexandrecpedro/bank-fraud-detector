package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "api_user")
public class ApiUserEntity {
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

    protected ApiUserEntity() {
    }

    static ApiUserEntity fromDomain(ApiUser user) {
        ApiUserEntity entity = new ApiUserEntity();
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

    ApiUser toDomain() {
        return new ApiUser(
            id, name, emailHash, cpfHash, passwordHash, role, active, createdBy, createdAt);
    }
}
