package com.ai.ml.weka.fraud.infrastructure.persistence.user;

import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.model.user.User;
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
        this.jdbcClient.sql("DELETE FROM users").update();
    }

    @Test
    void restoresSavedUserByIdUsernameEmailAndMobile() {
        User admin = this.userRepository.save(user(randomHash(), null, ERole.ADMIN, null));
        User client = user(randomHash(), randomHash(), ERole.CLIENT, admin.id());

        this.userRepository.save(client);

        assertThat(this.userRepository.findById(client.id())).contains(client);
        assertThat(this.userRepository.findByUsername(client.username())).contains(client);
        assertThat(this.userRepository.findByEmailHash(client.emailHash())).contains(client);
        assertThat(this.userRepository.findByMobileHash(client.mobileHash())).contains(client);
    }

    @Test
    void savesSeveralUsersWithoutEmail() {
        this.userRepository.save(user(null, randomHash(), ERole.CLIENT, null));
        User second = this.userRepository.save(user(null, randomHash(), ERole.CLIENT, null));

        assertThat(this.userRepository.findById(second.id())).contains(second);
    }

    @Test
    void savesSeveralUsersWithoutMobile() {
        this.userRepository.save(user(randomHash(), null, ERole.CLIENT, null));
        User second = this.userRepository.save(user(randomHash(), null, ERole.CLIENT, null));

        assertThat(this.userRepository.findById(second.id())).contains(second);
    }

    @Test
    void updatesExistingUser() {
        User saved = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        User changed = saved.withPasswordHash(randomHash());

        this.userRepository.save(changed);

        assertThat(this.userRepository.findById(saved.id())).contains(changed);
    }

    @Test
    void rejectsRepeatedUsername() {
        User first = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        User second = user(first.username(), randomHash(), randomHash(), ERole.CLIENT, null);

        assertThatThrownBy(() -> this.userRepository.save(second))
            .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void rejectsRepeatedEmail() {
        User first = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        User second = user(first.emailHash(), randomHash(), ERole.CLIENT, null);

        assertThatThrownBy(() -> this.userRepository.save(second))
            .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void rejectsRepeatedMobile() {
        User first = this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));
        User second = user(randomHash(), first.mobileHash(), ERole.CLIENT, null);

        assertThatThrownBy(() -> this.userRepository.save(second))
            .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void keepsOtherIntegrityFailures() {
        User orphan = user(randomHash(), randomHash(), ERole.CLIENT, UUID.randomUUID());

        assertThatThrownBy(() -> this.userRepository.save(orphan))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsActiveUsersByRole() {
        this.userRepository.save(user(randomHash(), randomHash(), ERole.CLIENT, null));

        assertThat(this.userRepository.existsActiveByRole(ERole.CLIENT)).isTrue();
        assertThat(this.userRepository.existsActiveByRole(ERole.ADMIN)).isFalse();
    }

    private static User user(String emailHash, String mobileHash, ERole role, UUID createdBy) {
        return user(randomUsername(), emailHash, mobileHash, role, createdBy);
    }

    private static User user(String username, String emailHash, String mobileHash, ERole role, UUID createdBy) {
        return new User(
            UUID.randomUUID(), "Test User", username, emailHash, mobileHash, randomHash(), role, true,
            createdBy, CREATED_AT);
    }

    private static String randomUsername() {
        return "u" + UUID.randomUUID().toString().substring(0, 13);
    }

    private static String randomHash() {
        return UUID.randomUUID().toString();
    }
}
