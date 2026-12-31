package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.function.UnaryOperator;

@Repository
public class JpaLoginAttemptsRepository implements ILoginAttemptsRepository {

    private final ISpringDataLoginAttemptRepository attemptRepository;
    private final ISpringDataApiUserRepository userRepository;

    public JpaLoginAttemptsRepository(ISpringDataLoginAttemptRepository attemptRepository,
                                      ISpringDataApiUserRepository userRepository) {
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginAttempts findByUserId(UUID userId) {
        return currentAttempts(userId);
    }

    @Override
    @Transactional
    public void update(UUID userId, UnaryOperator<LoginAttempts> change) {
        // The user row always exists, unlike the attempts row, so it is the one that can be locked.
        userRepository.findWithLockById(userId);
        LoginAttempts changed = change.apply(currentAttempts(userId));
        attemptRepository.save(LoginAttemptEntity.fromDomain(userId, changed));
    }

    private LoginAttempts currentAttempts(UUID userId) {
        return attemptRepository.findById(userId)
            .map(LoginAttemptEntity::toDomain)
            .orElseGet(LoginAttempts::none);
    }
}
