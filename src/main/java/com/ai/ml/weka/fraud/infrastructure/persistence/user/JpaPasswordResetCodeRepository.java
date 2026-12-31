package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IPasswordResetCodeRepository;
import com.ai.ml.weka.fraud.domain.model.user.PasswordResetCode;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaPasswordResetCodeRepository implements IPasswordResetCodeRepository {
    private final ISpringDataPasswordResetCodeRepository springDataPasswordResetCodeRepository;

    public JpaPasswordResetCodeRepository(
        ISpringDataPasswordResetCodeRepository springDataPasswordResetCodeRepository) {
        this.springDataPasswordResetCodeRepository = springDataPasswordResetCodeRepository;
    }

    @Override
    public void save(PasswordResetCode code) {
        this.springDataPasswordResetCodeRepository.save(PasswordResetCodeEntity.fromDomain(code));
    }

    @Override
    public Optional<PasswordResetCode> findByCodeHash(String codeHash) {
        return this.springDataPasswordResetCodeRepository.findByCodeHash(codeHash)
            .map(PasswordResetCodeEntity::toDomain);
    }

    @Override
    public boolean markUsed(UUID codeId, Instant now) {
        return this.springDataPasswordResetCodeRepository.markUsed(codeId, now) == 1;
    }

    @Override
    public void discardAllByUserId(UUID userId, Instant now) {
        this.springDataPasswordResetCodeRepository.discardAllByUserId(userId, now);
    }
}
