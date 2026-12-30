package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

public class ApiKeyConfigTest {
    private static final String CLIENT_HASH = "a".repeat(64);
    private static final String ADMIN_HASH = "b".repeat(64);

    @Test
    void keepsHashesInLowerCase() {
        ApiKeyConfig.ApiKeyProperties properties = new ApiKeyConfig.ApiKeyProperties(
            Map.of(ERole.CLIENT, "A".repeat(64), ERole.ADMIN, ADMIN_HASH));

        assertThat(properties.apiKeyHashes())
            .containsEntry(ERole.CLIENT, CLIENT_HASH)
            .containsEntry(ERole.ADMIN, ADMIN_HASH);
    }

    @Test
    void cannotBeChangedAfterCreation() {
        Map<ERole, String> source = new HashMap<>(Map.of(ERole.CLIENT, CLIENT_HASH, ERole.ADMIN, ADMIN_HASH));
        ApiKeyConfig.ApiKeyProperties properties = new ApiKeyConfig.ApiKeyProperties(source);

        source.put(ERole.CLIENT, ADMIN_HASH);

        assertThat(properties.apiKeyHashes()).containsEntry(ERole.CLIENT, CLIENT_HASH);
        assertThatThrownBy(() -> properties.apiKeyHashes().put(ERole.CLIENT, ADMIN_HASH))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @EnumSource(ERole.class)
    void rejectsRoleWithoutHash(ERole role) {
        Map<ERole, String> hashes = new HashMap<>(Map.of(ERole.CLIENT, CLIENT_HASH, ERole.ADMIN, ADMIN_HASH));
        hashes.remove(role);

        assertThatIllegalArgumentException()
            .isThrownBy(() -> new ApiKeyConfig.ApiKeyProperties(hashes))
            .withMessageContaining("FRAUD_" + role + "_API_KEY_HASH");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "abc",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "gggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggg"
    })
    void rejectsValueThatIsNotASha256Hex(String hash) {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new ApiKeyConfig.ApiKeyProperties(
                Map.of(ERole.CLIENT, hash, ERole.ADMIN, ADMIN_HASH)))
            .withMessageContaining("FRAUD_CLIENT_API_KEY_HASH");
    }

    @Test
    void rejectsSameKeyForTwoRoles() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new ApiKeyConfig.ApiKeyProperties(
                Map.of(ERole.CLIENT, CLIENT_HASH, ERole.ADMIN, "A".repeat(64))))
            .withMessageContaining("different");
    }

    @Test
    void doesNotPrintTheHashes() {
        ApiKeyConfig.ApiKeyProperties properties = new ApiKeyConfig.ApiKeyProperties(
            Map.of(ERole.CLIENT, CLIENT_HASH, ERole.ADMIN, ADMIN_HASH));

        assertThat(properties.toString()).doesNotContain(CLIENT_HASH, ADMIN_HASH);
    }
}
