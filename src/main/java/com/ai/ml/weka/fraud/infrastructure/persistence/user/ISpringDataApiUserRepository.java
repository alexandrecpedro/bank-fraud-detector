package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface ISpringDataApiUserRepository extends JpaRepository<ApiUserEntity, UUID> {

    Optional<ApiUserEntity> findByEmailHash(String emailHash);

    Optional<ApiUserEntity> findByCpfHash(String cpfHash);

    boolean existsByRoleAndActiveTrue(ERole role);

    /** Locks the user row until the transaction ends, so that changes about the user run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ApiUserEntity> findWithLockById(UUID id);
}
