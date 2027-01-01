package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.model.user.User;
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
        Set.of("uq_users_username", "uq_users_email_hash", "uq_users_mobile_hash");

    private final IUserEntityRepository userEntityRepository;

    public JpaUserRepository(IUserEntityRepository userEntityRepository) {
        this.userEntityRepository = userEntityRepository;
    }

    @Override
    public User save(User user) {
        try {
            return this.userEntityRepository.saveAndFlush(UserEntity.fromDomain(user))
                .toDomain();
        } catch (DataIntegrityViolationException failure) {
            throw translate(failure);
        }
    }

    @Override
    public Optional<User> findById(UUID id) {
        return this.userEntityRepository.findById(id)
            .map(UserEntity::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return this.userEntityRepository.findByUsername(username)
            .map(UserEntity::toDomain);
    }

    @Override
    public Optional<User> findByEmailHash(String emailHash) {
        return this.userEntityRepository.findByEmailHash(emailHash)
            .map(UserEntity::toDomain);
    }

    @Override
    public Optional<User> findByMobileHash(String mobileHash) {
        return this.userEntityRepository.findByMobileHash(mobileHash)
            .map(UserEntity::toDomain);
    }

    @Override
    public boolean existsActiveByRole(ERole role) {
        return this.userEntityRepository.existsByRoleAndActiveTrue(role);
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
