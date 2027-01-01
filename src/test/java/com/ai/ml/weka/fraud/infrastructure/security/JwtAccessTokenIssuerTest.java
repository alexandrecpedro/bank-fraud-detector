package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JwtAccessTokenIssuerTest {
    private final Map<ESecretKey, SecretKey> keys = new EnumMap<>(Map.of(
        ESecretKey.TOKEN_SIGNING, randomKey(),
        ESecretKey.PII_HASHING, randomKey()));

    private final JwtAccessTokenIssuer issuer = new JwtAccessTokenIssuer(keys::get);

    // JWT dates have second precision.
    private final Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final Instant expiresAt = issuedAt.plus(Duration.ofMinutes(15));

    private final User user = new User(
        UUID.randomUUID(), "Maria Silva", "maria", UUID.randomUUID().toString(), UUID.randomUUID().toString(),
        UUID.randomUUID().toString(), ERole.CLIENT, true, null, issuedAt);

    @Test
    void carriesOnlyTheIdentifiersTheRoleAndTheDates() {
        UUID sessionId = UUID.randomUUID();

        Jwt token = decode(issuer.issue(user, sessionId, issuedAt, expiresAt), ESecretKey.TOKEN_SIGNING);

        assertThat(token.getClaims()).containsOnlyKeys(
            "sub", ETokenClaim.SESSION_ID.claimName(), ETokenClaim.ROLE.claimName(), "iat", "exp");
        assertThat(token.getSubject()).isEqualTo(user.id().toString());
        assertThat(token.getClaimAsString(ETokenClaim.SESSION_ID.claimName())).isEqualTo(sessionId.toString());
        assertThat(token.getClaimAsString(ETokenClaim.ROLE.claimName())).isEqualTo(ERole.CLIENT.name());
        assertThat(token.getIssuedAt()).isEqualTo(issuedAt);
        assertThat(token.getExpiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void cannotBeVerifiedWithAnotherKey() {
        String token = issuer.issue(user, UUID.randomUUID(), issuedAt, expiresAt);

        assertThatThrownBy(() -> decode(token, ESecretKey.PII_HASHING))
            .isInstanceOf(BadJwtException.class);
    }

    private Jwt decode(String token, ESecretKey key) {
        return NimbusJwtDecoder.withSecretKey(keys.get(key))
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
            .decode(token);
    }

    private static SecretKey randomKey() {
        try {
            return KeyGenerator.getInstance("HmacSHA256").generateKey();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
