package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public class JpaUserRepository implements IUserRepository {
    private static final Set<String> DUPLICATE_USER_CONSTRAINTS =
        Set.of("uq_api_user_email_hash", "uq_api_user_cpf_hash");

    private final ISpringDataApiUserRepository springDataApiUserRepository;

    public JpaUserRepository(ISpringDataApiUserRepository springDataApiUserRepository) {
        this.springDataApiUserRepository = springDataApiUserRepository;
    }

    @Override
    public ApiUser save(ApiUser user) {
        try {
            return this.springDataApiUserRepository.saveAndFlush(ApiUserEntity.fromDomain(user))
                .toDomain();
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    @Override
    public Optional<ApiUser> findById(UUID id) {
        return this.springDataApiUserRepository.findById(id)
            .map(ApiUserEntity::toDomain);
    }

    @Override
    public Optional<ApiUser> findByEmailHash(String emailHash) {
        return this.springDataApiUserRepository.findByEmailHash(emailHash)
            .map(ApiUserEntity::toDomain);
    }

    @Override
    public Optional<ApiUser> findByCpfHash(String cpfHash) {
        return this.springDataApiUserRepository.findByCpfHash(cpfHash)
            .map(ApiUserEntity::toDomain);
    }

    @Override
    public boolean existsActiveByRole(ERole role) {
        return this.springDataApiUserRepository.existsByRoleAndActiveTrue(role);
    }

    private static RuntimeException translate(DataIntegrityViolationException failure) {
        return Optional.ofNullable(failure.getCause())
            .filter(ConstraintViolationException.class::isInstance)
            .map(ConstraintViolationException.class::cast)
            .map(ConstraintViolationException::getConstraintName)
            .filter(DUPLICATE_USER_CONSTRAINTS::contains)
            .<RuntimeException>map(constraint -> new DuplicateUserException())
            .orElse(failure);
    }
}
