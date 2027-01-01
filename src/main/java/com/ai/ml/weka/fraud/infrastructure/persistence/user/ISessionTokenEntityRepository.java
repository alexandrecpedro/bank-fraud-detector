package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ISessionTokenEntityRepository extends JpaRepository<SessionTokenEntity, UUID> {

    @EntityGraph(attributePaths = "session")
    Optional<SessionTokenEntity> findByRefreshTokenHash(String refreshTokenHash);
}
