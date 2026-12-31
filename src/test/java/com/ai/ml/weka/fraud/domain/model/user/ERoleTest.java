package com.ai.ml.weka.fraud.domain.model.user;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

public class ERoleTest {
    @ParameterizedTest
    @CsvSource({
        "ADMIN, ADMIN, true",
        "ADMIN, CLIENT, true",
        "CLIENT, CLIENT, true",
        "CLIENT, ADMIN, false"
    })
    void allowsOnlyTheRolesEachRoleCanRegister(ERole creator, ERole target, boolean allowed) {
        assertThat(creator.canCreate(target)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @CsvSource({
        "ADMIN, ROLE_ADMIN",
        "CLIENT, ROLE_CLIENT"
    })
    void namesTheAuthorityWithTheSpringRolePrefix(ERole role, String authority) {
        assertThat(role.authority()).isEqualTo(authority);
    }
}
