package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;

/** Translates domain roles into Spring Security authority names. */
public final class RoleAuthorities {
    /** Prefix expected by Spring Security's {@code hasRole}. */
    private static final String PREFIX = "ROLE_";

    private RoleAuthorities() {
    }

    public static String of(ERole role) {
        return PREFIX + role.name();
    }
}
