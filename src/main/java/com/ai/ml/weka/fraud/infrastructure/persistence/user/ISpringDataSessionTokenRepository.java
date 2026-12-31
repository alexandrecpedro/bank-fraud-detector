package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ISpringDataSessionTokenRepository extends JpaRepository<SessionTokenEntity, UUID> {

    @EntityGraph(attributePaths = "session")
    Optional<SessionTokenEntity> findByRefreshTokenHash(String refreshTokenHash);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE SessionTokenEntity t
           SET t.replacedAt = :now
         WHERE t.id = :id
           AND t.replacedAt IS NULL
           AND EXISTS (SELECT s.id
                         FROM AuthSessionEntity s
                        WHERE s = t.session AND s.revokedAt IS NULL)
        """)
    int markReplaced(@Param("id") UUID id, @Param("now") Instant now);
}
