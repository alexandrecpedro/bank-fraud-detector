package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

public class RoleAuthoritiesTest {
    @ParameterizedTest
    @CsvSource({
        "ADMIN, ROLE_ADMIN",
        "CLIENT, ROLE_CLIENT"
    })
    void namesTheAuthorityWithTheSpringRolePrefix(ERole role, String authority) {
        assertThat(RoleAuthorities.of(role)).isEqualTo(authority);
    }
}
