package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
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
public class JpaUserRepositoryIT {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void setUp() {
        this.jdbcClient.sql("DELETE FROM api_user").update();
    }

    @Test
    void restoresSavedUserByIdEmailAndCpf() {
        ApiUser admin = this.userRepository.save(user(randomHash(), null, ERole.ADMIN, null));
        ApiUser client = user(randomHash(), randomHash(), ERole.CLIENT, admin.id());

        this.userRepository.save(client);

        assertThat(this.userRepository.findById(client.id())).contains(client);
        assertThat(this.userRepository.findByEmailHash(client.emailHash())).contains(client);
        assertThat(this.userRepository.findByCpfHash(client.cpfHash())).contains(client);
    }

    @Test
    void updatesExistingUser() {
        ApiUser saved = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        ApiUser changed = saved.withPasswordHash(randomHash());

        this.userRepository.save(changed);

        assertThat(this.userRepository.findById(saved.id())).contains(changed);
    }

    @Test
    void rejectsRepeatedEmail() {
        ApiUser first = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        ApiUser second = user(first.emailHash(), randomHash(), ERole.CLIENT, null);

        assertThatThrownBy(() -> this.userRepository.save(second))
            .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void rejectsRepeatedCpf() {
        ApiUser first = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        ApiUser second = user(randomHash(), first.cpfHash(), ERole.CLIENT, null);

        assertThatThrownBy(() -> this.userRepository.save(second))
            .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void keepsOtherIntegrityFailures() {
        ApiUser orphan = user(randomHash(), randomHash(), ERole.CLIENT, UUID.randomUUID());

        assertThatThrownBy(() -> this.userRepository.save(orphan))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsActiveUsersByRole() {
        this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));

        assertThat(this.userRepository.existsActiveByRole(ERole.CLIENT)).isTrue();
        assertThat(this.userRepository.existsActiveByRole(ERole.ADMIN)).isFalse();
    }

    private static ApiUser user(String emailHash, String cpfHash, ERole role, UUID createdBy) {
        return new ApiUser(
            UUID.randomUUID(), "Test User", emailHash, cpfHash, randomHash(), role, true, createdBy, CREATED_AT);
    }

    private static String randomHash() {
        return UUID.randomUUID().toString();
    }
}
