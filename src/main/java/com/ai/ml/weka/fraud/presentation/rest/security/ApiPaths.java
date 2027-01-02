package com.ai.ml.weka.fraud.presentation.rest.security;

/** Paths that more than one security component has to recognise. */
public final class ApiPaths {

    public static final String LOGIN = "/api/v1/auth/login";
    public static final String LOGOUT = "/api/v1/auth/logout";
    public static final String HEALTH = "/actuator/health/**";

    private ApiPaths() {
    }
}
