package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtAccessTokenVerifierTest {
    private final SecretKey signingKey = randomKey();

    // JWT dates have second precision.
    private final Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final Instant expiresAt = issuedAt.plus(Duration.ofMinutes(15));

    private final UUID sessionId = UUID.randomUUID();
    private final ApiUser user = new ApiUser(
        UUID.randomUUID(), "Maria Silva", UUID.randomUUID().toString(), UUID.randomUUID().toString(),
        UUID.randomUUID().toString(), ERole.ADMIN, true, null, issuedAt);

    @Test
    void identifiesTheUserAndTheSessionOfItsOwnToken() {
        assertThat(verifierAt(issuedAt).verify(tokenSignedWith(signingKey)))
            .contains(new AuthenticatedUser(user.id(), sessionId, ERole.ADMIN));
    }

    @Test
    void rejectsAnExpiredToken() {
        // Past the 60 seconds of clock skew that the validator tolerates.
        Instant later = expiresAt.plus(Duration.ofMinutes(2));

        assertThat(verifierAt(later).verify(tokenSignedWith(signingKey))).isEmpty();
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        assertThat(verifierAt(issuedAt).verify(tokenSignedWith(randomKey()))).isEmpty();
    }

    @Test
    void rejectsATextThatIsNotAToken() {
        assertThat(verifierAt(issuedAt).verify(UUID.randomUUID().toString())).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("requiredClaims")
    void rejectsATokenWithoutARequiredClaim(String claim) {
        assertThat(verifierAt(issuedAt).verify(tokenWithout(claim))).isEmpty();
    }

    private static Stream<String> requiredClaims() {
        return Stream.of(JwtClaimNames.SUB, ETokenClaim.SESSION_ID.claimName(), ETokenClaim.ROLE.claimName());
    }

    private JwtAccessTokenVerifier verifierAt(Instant now) {
        return new JwtAccessTokenVerifier(secretKey -> signingKey, Clock.fixed(now, ZoneOffset.UTC));
    }

    private String tokenSignedWith(SecretKey key) {
        return new JwtAccessTokenIssuer(secretKey -> key).issue(user, sessionId, issuedAt, expiresAt);
    }

    private String tokenWithout(String claim) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(user.id().toString())
            .claim(ETokenClaim.SESSION_ID.claimName(), sessionId.toString())
            .claim(ETokenClaim.ROLE.claimName(), user.role().name())
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .claims(all -> all.remove(claim))
            .build();

        return NimbusJwtEncoder.withSecretKey(signingKey)
            .algorithm(MacAlgorithm.HS256)
            .build()
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    }

    private static SecretKey randomKey() {
        try {
            return KeyGenerator.getInstance("HmacSHA256").generateKey();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
