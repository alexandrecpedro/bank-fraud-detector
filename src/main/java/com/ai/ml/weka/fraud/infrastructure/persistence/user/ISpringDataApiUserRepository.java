package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ISpringDataApiUserRepository extends JpaRepository<ApiUserEntity, UUID> {

    Optional<ApiUserEntity> findByEmailHash(String emailHash);

    Optional<ApiUserEntity> findByCpfHash(String cpfHash);

    boolean existsByRoleAndActiveTrue(ERole role);
}
