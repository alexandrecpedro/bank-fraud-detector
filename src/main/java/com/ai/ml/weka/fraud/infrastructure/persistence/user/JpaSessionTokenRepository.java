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
    private final ISpringDataSessionTokenRepository springDataSessionTokenRepository;
    private final ISpringDataAuthSessionRepository springDataAuthSessionRepository;

    public JpaSessionTokenRepository(ISpringDataSessionTokenRepository springDataSessionTokenRepository,
                                     ISpringDataAuthSessionRepository springDataAuthSessionRepository) {
        this.springDataSessionTokenRepository = springDataSessionTokenRepository;
        this.springDataAuthSessionRepository = springDataAuthSessionRepository;
    }

    @Override
    @Transactional
    public void save(SessionToken token) {
        AuthSessionEntity session = this.springDataAuthSessionRepository.findById(token.sessionId())
            .orElseGet(() -> this.springDataAuthSessionRepository.save(AuthSessionEntity.fromDomain(token)));
        this.springDataSessionTokenRepository.save(SessionTokenEntity.fromDomain(token, session));
    }

    @Override
    public Optional<SessionToken> findByRefreshTokenHash(String refreshTokenHash) {
        return this.springDataSessionTokenRepository.findByRefreshTokenHash(refreshTokenHash)
            .map(SessionTokenEntity::toDomain);
    }

    @Override
    public boolean markReplaced(UUID tokenId, Instant now) {
        return this.springDataSessionTokenRepository.markReplaced(tokenId, now) == 1;
    }

    @Override
    public boolean isSessionActive(UUID sessionId) {
        return this.springDataAuthSessionRepository.existsByIdAndRevokedAtIsNull(sessionId);
    }

    @Override
    public void revokeSession(UUID sessionId, Instant now) {
        this.springDataAuthSessionRepository.revoke(sessionId, now);
    }

    @Override
    public void revokeAllByUserId(UUID userId, Instant now) {
        this.springDataAuthSessionRepository.revokeAllByUserId(userId, now);
    }
}
