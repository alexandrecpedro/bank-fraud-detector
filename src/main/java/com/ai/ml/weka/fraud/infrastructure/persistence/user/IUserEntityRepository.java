package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface IUserEntityRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmailHash(String emailHash);

    Optional<UserEntity> findByCpfHash(String cpfHash);

    boolean existsByRoleAndActiveTrue(ERole role);

    /** Locks the user row until the transaction ends, so that changes about the user run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findWithLockById(UUID id);
}
