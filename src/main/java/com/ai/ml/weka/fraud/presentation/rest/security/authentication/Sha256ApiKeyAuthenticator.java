package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

@Component
public class Sha256ApiKeyAuthenticator implements IApiKeyAuthenticator {
    private final Map<ERole, byte[]> hashes = new EnumMap<>(ERole.class);

    public Sha256ApiKeyAuthenticator(ApiKeyConfig.ApiKeyProperties properties) {
        properties.apiKeyHashes().forEach((role, hex) -> hashes.put(role, HexFormat.of().parseHex(hex)));
    }

    @Override
    public Optional<ERole> authenticate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }
        byte[] candidate = sha256(rawKey);
        return hashes.entrySet().stream()
            .filter(entry -> MessageDigest.isEqual(entry.getValue(), candidate))
            .map(Map.Entry::getKey)
            .findFirst();
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available!", e);
        }
    }
}
