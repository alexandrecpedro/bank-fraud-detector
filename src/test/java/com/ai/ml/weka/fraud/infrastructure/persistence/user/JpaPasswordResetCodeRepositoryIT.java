package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IPasswordResetCodeRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.PasswordResetCode;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class JpaPasswordResetCodeRepositoryIT {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    @Autowired
    private IPasswordResetCodeRepository passwordResetCodeRepository;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private JdbcClient jdbcClient;

    private UUID userId;

    @BeforeEach
    void setUp() {
        this.jdbcClient.sql("DELETE FROM users").update();
        this.userId = saveUser();
    }

    @Test
    void restoresSavedCode() {
        PasswordResetCode code = saveCode(this.userId, null);

        assertThat(this.passwordResetCodeRepository.findByCodeHash(code.codeHash())).contains(code);
    }

    @Test
    void findsNothingForUnknownHash() {
        assertThat(this.passwordResetCodeRepository.findByCodeHash(randomHash())).isEmpty();
    }

    @Test
    void marksCodeUsedOnlyOnce() {
        PasswordResetCode code = saveCode(this.userId, null);

        assertThat(this.passwordResetCodeRepository.markUsed(code.id(), NOW)).isTrue();
        assertThat(this.passwordResetCodeRepository.markUsed(code.id(), LATER)).isFalse();
        assertThat(usedAt(code)).isEqualTo(NOW);
    }

    @Test
    void discardsOnlyPendingCodesOfTheUser() {
        PasswordResetCode pending = saveCode(this.userId, null);
        PasswordResetCode used = saveCode(this.userId, NOW);
        PasswordResetCode fromAnotherUser = saveCode(saveUser(), null);

        this.passwordResetCodeRepository.discardAllByUserId(this.userId, LATER);

        assertThat(usedAt(pending)).isEqualTo(LATER);
        assertThat(usedAt(used)).isEqualTo(NOW);
        assertThat(usedAt(fromAnotherUser)).isNull();
    }

    private PasswordResetCode saveCode(UUID ownerId, Instant usedAt) {
        PasswordResetCode code = new PasswordResetCode(UUID.randomUUID(), ownerId, randomHash(), NOW, usedAt);
        this.passwordResetCodeRepository.save(code);
        return code;
    }

    private Instant usedAt(PasswordResetCode code) {
        return this.passwordResetCodeRepository.findByCodeHash(code.codeHash()).orElseThrow().usedAt();
    }

    private UUID saveUser() {
        String username = "user" + UUID.randomUUID().toString().substring(0, 8);
        User user = new User(UUID.randomUUID(), "Test User", username, randomHash(), randomHash(), randomHash(),
            ERole.CLIENT, true, null, NOW);
        return this.userRepository.save(user).id();
    }

    private static String randomHash() {
        return UUID.randomUUID().toString();
    }
}
