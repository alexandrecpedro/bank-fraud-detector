package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

public enum ERole {
    CLIENT,
    ADMIN;

    /**
     * Authority name in the format expected by Spring Security's {@code hasRole}.
     */
    public String authority() {
        return "ROLE_" + name();
    }
}
