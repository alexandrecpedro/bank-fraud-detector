package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

public interface ISpringDataAuthSessionRepository extends JpaRepository<AuthSessionEntity, UUID> {

    boolean existsByIdAndRevokedAtIsNull(UUID id);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE AuthSessionEntity s
           SET s.revokedAt = :now
         WHERE s.id = :id AND s.revokedAt IS NULL
        """)
    void revoke(@Param("id") UUID id, @Param("now") Instant now);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE AuthSessionEntity s
           SET s.revokedAt = :now
         WHERE s.userId = :userId AND s.revokedAt IS NULL
        """)
    void revokeAllByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
