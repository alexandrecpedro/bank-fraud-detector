package com.ai.ml.weka.fraud.infrastructure.security;

/** Custom claims of the access token; the standard ones (sub, iat, exp) come from the library. */
public enum ETokenClaim {
    SESSION_ID("sid"),
    ROLE("role");

    private final String claimName;

    ETokenClaim(String claimName) {
        this.claimName = claimName;
    }

    public String claimName() {
        return claimName;
    }
}
