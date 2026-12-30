package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Configuration
@EnableConfigurationProperties(ApiKeyConfig.ApiKeyProperties.class)
public class ApiKeyConfig {
    @ConfigurationProperties("fraud.security")
    public record ApiKeyProperties(@DefaultValue Map<ERole, String> apiKeyHashes) {
        private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-fA-F]{64}");

        public ApiKeyProperties {
            Map<ERole, String> normalized = new EnumMap<>(ERole.class);
            for (ERole role : ERole.values()) {
                String hash = apiKeyHashes.get(role);
                if (hash == null || !SHA_256_HEX.matcher(hash).matches()) {
                    throw new IllegalArgumentException("The API key hash of role " + role
                        + " is missing or is not a 64-character SHA-256 hex (set FRAUD_" + role + "_API_KEY_HASH)");
                }
                normalized.put(role, hash.toLowerCase(Locale.ROOT));
            }
            if (normalized.values().stream().distinct().count() < normalized.size()) {
                throw new IllegalArgumentException("Each role must have a different API key hash");
            }
            apiKeyHashes = Collections.unmodifiableMap(normalized);
        }

        @Override
        public String toString() {
            return "ApiKeyProperties[apiKeyHashes=<redacted>]";
        }
    }
}
