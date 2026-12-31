package com.ai.ml.weka.fraud.infrastructure.security;

/** Secret keys that the application generates and keeps for itself. */
public enum ESecretKey {
    PII_HASHING("pii-hmac.key"),
    TOKEN_SIGNING("token-signing.key");

    private final String fileName;

    ESecretKey(String fileName) {
        this.fileName = fileName;
    }

    public String fileName() {
        return fileName;
    }
}
