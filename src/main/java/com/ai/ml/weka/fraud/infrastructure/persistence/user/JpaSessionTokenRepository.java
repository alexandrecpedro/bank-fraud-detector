package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.domain.model.user.SessionToken;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaSessionTokenRepository implements ISessionTokenRepository {
    private final ISessionTokenEntityRepository sessionTokenEntityRepository;
    private final IAuthSessionEntityRepository authSessionEntityRepository;

    public JpaSessionTokenRepository(ISessionTokenEntityRepository sessionTokenEntityRepository,
                                     IAuthSessionEntityRepository authSessionEntityRepository) {
        this.sessionTokenEntityRepository = sessionTokenEntityRepository;
        this.authSessionEntityRepository = authSessionEntityRepository;
    }

    @Override
    @Transactional
    public void save(SessionToken token) {
        AuthSessionEntity session = this.authSessionEntityRepository.findById(token.sessionId())
            .orElseGet(() -> this.authSessionEntityRepository.save(AuthSessionEntity.fromDomain(token)));
        this.sessionTokenEntityRepository.save(SessionTokenEntity.fromDomain(token, session));
    }

    @Override
    public Optional<SessionToken> findByRefreshTokenHash(String refreshTokenHash) {
        return this.sessionTokenEntityRepository.findByRefreshTokenHash(refreshTokenHash)
            .map(SessionTokenEntity::toDomain);
    }

    @Override
    public boolean markReplaced(UUID tokenId, Instant now) {
        return this.sessionTokenEntityRepository.markReplaced(tokenId, now) == 1;
    }

    @Override
    public boolean isSessionActive(UUID sessionId) {
        return this.authSessionEntityRepository.existsByIdAndRevokedAtIsNull(sessionId);
    }

    @Override
    public void revokeSession(UUID sessionId, Instant now) {
        this.authSessionEntityRepository.revoke(sessionId, now);
    }

    @Override
    public void revokeAllByUserId(UUID userId, Instant now) {
        this.authSessionEntityRepository.revokeAllByUserId(userId, now);
    }
}
