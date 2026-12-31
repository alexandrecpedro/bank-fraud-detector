package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ISpringDataPasswordResetCodeRepository extends JpaRepository<PasswordResetCodeEntity, UUID> {

    Optional<PasswordResetCodeEntity> findByCodeHash(String codeHash);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE PasswordResetCodeEntity c
           SET c.usedAt = :now
         WHERE c.id = :id AND c.usedAt IS NULL
        """)
    int markUsed(@Param("id") UUID id, @Param("now") Instant now);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE PasswordResetCodeEntity c
           SET c.usedAt = :now
         WHERE c.userId = :userId AND c.usedAt IS NULL
        """)
    void discardAllByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
