package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.SessionToken;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class JpaSessionTokenRepositoryIT {
    private static final Instant ISSUED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant LATER = ISSUED_AT.plusSeconds(60);

    @Autowired
    private ISessionTokenRepository sessionTokenRepository;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private JdbcClient jdbcClient;

    private UUID userId;

    @BeforeEach
    void setUp() {
        this.jdbcClient.sql("DELETE FROM api_user").update();
        this.userId = saveUser();
    }

    @Test
    void restoresSavedTokenByHash() {
        SessionToken token = token(UUID.randomUUID(), this.userId);

        this.sessionTokenRepository.save(token);

        assertThat(this.sessionTokenRepository.findByRefreshTokenHash(token.refreshTokenHash())).contains(token);
        assertThat(this.sessionTokenRepository.isSessionActive(token.sessionId())).isTrue();
    }

    @Test
    void keepsOneSessionForItsTokens() {
        UUID sessionId = UUID.randomUUID();
        SessionToken first = token(sessionId, this.userId);
        SessionToken second = token(sessionId, this.userId);

        this.sessionTokenRepository.save(first);
        this.sessionTokenRepository.save(second);

        assertThat(this.sessionTokenRepository.findByRefreshTokenHash(first.refreshTokenHash())).contains(first);
        assertThat(this.sessionTokenRepository.findByRefreshTokenHash(second.refreshTokenHash())).contains(second);
    }

    @Test
    void replacesTokenOnlyOnce() {
        SessionToken token = token(UUID.randomUUID(), this.userId);
        this.sessionTokenRepository.save(token);

        assertThat(this.sessionTokenRepository.markReplaced(token.id(), LATER)).isTrue();
        assertThat(this.sessionTokenRepository.markReplaced(token.id(), LATER)).isFalse();
        assertThat(this.sessionTokenRepository.findByRefreshTokenHash(token.refreshTokenHash()))
            .get()
            .extracting(SessionToken::replacedAt)
            .isEqualTo(LATER);
    }

    @Test
    void doesNotReplaceTokenOfRevokedSession() {
        SessionToken token = token(UUID.randomUUID(), this.userId);
        this.sessionTokenRepository.save(token);

        this.sessionTokenRepository.revokeSession(token.sessionId(), LATER);

        assertThat(this.sessionTokenRepository.markReplaced(token.id(), LATER)).isFalse();
        assertThat(this.sessionTokenRepository.isSessionActive(token.sessionId())).isFalse();
    }

    @Test
    void doesNotReactivateRevokedSession() {
        UUID sessionId = UUID.randomUUID();
        this.sessionTokenRepository.save(token(sessionId, this.userId));
        this.sessionTokenRepository.revokeSession(sessionId, LATER);
        SessionToken lateToken = token(sessionId, this.userId);

        this.sessionTokenRepository.save(lateToken);

        assertThat(this.sessionTokenRepository.isSessionActive(sessionId)).isFalse();
        assertThat(this.sessionTokenRepository.findByRefreshTokenHash(lateToken.refreshTokenHash()))
            .get()
            .extracting(SessionToken::revokedAt)
            .isEqualTo(LATER);
    }

    @Test
    void revokesOnlyTheSessionsOfTheUser() {
        SessionToken first = token(UUID.randomUUID(), this.userId);
        SessionToken second = token(UUID.randomUUID(), this.userId);
        SessionToken otherUser = token(UUID.randomUUID(), saveUser());
        this.sessionTokenRepository.save(first);
        this.sessionTokenRepository.save(second);
        this.sessionTokenRepository.save(otherUser);

        this.sessionTokenRepository.revokeAllByUserId(this.userId, LATER);

        assertThat(this.sessionTokenRepository.isSessionActive(first.sessionId())).isFalse();
        assertThat(this.sessionTokenRepository.isSessionActive(second.sessionId())).isFalse();
        assertThat(this.sessionTokenRepository.isSessionActive(otherUser.sessionId())).isTrue();
    }

    @Test
    void leavesNoSessionWhenTokenIsRejected() {
        SessionToken saved = token(UUID.randomUUID(), this.userId);
        this.sessionTokenRepository.save(saved);
        SessionToken repeatedHash = new SessionToken(UUID.randomUUID(), UUID.randomUUID(), this.userId,
            saved.refreshTokenHash(), ISSUED_AT, null, null);

        assertThatThrownBy(() -> this.sessionTokenRepository.save(repeatedHash))
            .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(this.sessionTokenRepository.isSessionActive(repeatedHash.sessionId())).isFalse();
    }

    private UUID saveUser() {
        ApiUser user = new ApiUser(UUID.randomUUID(), "Test User", randomHash(), randomHash(), randomHash(),
            ERole.CLIENT, true, null, ISSUED_AT);
        return this.userRepository.save(user).id();
    }

    private static SessionToken token(UUID sessionId, UUID userId) {
        return new SessionToken(UUID.randomUUID(), sessionId, userId, randomHash(), ISSUED_AT, null, null);
    }

    private static String randomHash() {
        return UUID.randomUUID().toString();
    }
}
