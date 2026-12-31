package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.SessionToken;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "session_token")
public class SessionTokenEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, updatable = false)
    private AuthSessionEntity session;

    @Column(name = "refresh_token_hash", nullable = false, updatable = false)
    private String refreshTokenHash;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "replaced_at")
    private Instant replacedAt;

    protected SessionTokenEntity() {
    }

    static SessionTokenEntity fromDomain(SessionToken token, AuthSessionEntity session) {
        SessionTokenEntity entity = new SessionTokenEntity();
        entity.id = token.id();
        entity.session = session;
        entity.refreshTokenHash = token.refreshTokenHash();
        entity.issuedAt = token.issuedAt();
        entity.replacedAt = token.replacedAt();
        return entity;
    }

    SessionToken toDomain() {
        return new SessionToken(
            id, session.id(), session.userId(), refreshTokenHash, issuedAt, replacedAt, session.revokedAt());
    }
}
