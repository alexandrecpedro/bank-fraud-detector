package com.ai.ml.weka.fraud.domain.model.user;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ERole {
    CLIENT,
    ADMIN;

    private static final Map<ERole, Set<ERole>> CREATABLE_ROLES = new EnumMap<>(Map.of(
        ADMIN, EnumSet.of(ADMIN, CLIENT),
        CLIENT, EnumSet.of(CLIENT)));

    /**
     * Whether a user with this role may register a user with the target role.
     */
    public boolean canCreate(ERole target) {
        return CREATABLE_ROLES.get(this).contains(target);
    }

    /**
     * Authority name in the format expected by Spring Security's {@code hasRole}.
     */
    public String authority() {
        return "ROLE_" + name();
    }
}
