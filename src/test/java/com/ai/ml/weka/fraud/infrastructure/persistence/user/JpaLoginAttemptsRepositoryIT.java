package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class JpaLoginAttemptsRepositoryIT {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final int CONCURRENT_FAILURES = 4;

    @Autowired
    private ILoginAttemptsRepository loginAttemptsRepository;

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
    void returnsNoFailuresForUserWithoutAttempts() {
        assertThat(this.loginAttemptsRepository.findByUserId(this.userId)).isEqualTo(LoginAttempts.none());
    }

    @Test
    void restoresUpdatedAttempts() {
        LoginAttempts locked = new LoginAttempts(5, NOW.plusSeconds(900));

        this.loginAttemptsRepository.update(this.userId, attempts -> attempts.registerFailure(NOW));
        this.loginAttemptsRepository.update(this.userId, attempts -> locked);

        assertThat(this.loginAttemptsRepository.findByUserId(this.userId)).isEqualTo(locked);
    }

    @Test
    void countsConcurrentFailures() throws Exception {
        Callable<Void> failedLogin = () -> {
            this.loginAttemptsRepository.update(this.userId, attempts -> attempts.registerFailure(NOW));
            return null;
        };
        List<Callable<Void>> failedLogins = Collections.nCopies(CONCURRENT_FAILURES, failedLogin);

        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_FAILURES)) {
            for (Future<Void> result : executor.invokeAll(failedLogins)) {
                result.get();
            }
        }

        assertThat(this.loginAttemptsRepository.findByUserId(this.userId).failures())
            .isEqualTo(CONCURRENT_FAILURES);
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
