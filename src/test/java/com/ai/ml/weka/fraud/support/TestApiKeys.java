package com.ai.ml.weka.fraud.support;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Dummy API keys of the tests; their hashes are computed at runtime. */
public final class TestApiKeys {
    public static final String HEADER = "X-API-Key";
    public static final String CLIENT = "test-client-api-key";
    public static final String ADMIN = "test-admin-api-key";

    private static final String ALGORITHM = "SHA-256";

    private TestApiKeys() {
    }

    public static String hashOf(String rawKey) {
        try {
            byte[] digest = MessageDigest.getInstance(ALGORITHM)
                .digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(ALGORITHM + " is not available!", exception);
        }
    }
}
