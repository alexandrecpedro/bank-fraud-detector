package com.ai.ml.weka.fraud.presentation.rest.documentation;

/** Names of the OpenAPI security schemes referenced by the controllers. */
public final class SecuritySchemes {
    /** Must match the scheme declared in the OpenAPI configuration. */
    public static final String API_KEY = "ApiKeyAuth";
    /** Must match the scheme declared in the OpenAPI configuration. */
    public static final String BEARER = "BearerAuth";
    public static final String REQUIRES_ADMIN = "Requires the ADMIN role!";
    public static final String REQUIRES_CLIENT_OR_ADMIN = "Requires the CLIENT or ADMIN role!";

    private SecuritySchemes() {
    }
}
