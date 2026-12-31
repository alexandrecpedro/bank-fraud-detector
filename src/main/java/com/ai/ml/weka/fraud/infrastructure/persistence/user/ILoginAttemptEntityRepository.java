package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ILoginAttemptEntityRepository extends JpaRepository<LoginAttemptEntity, UUID> {
}
