package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IAccessTokenVerifier;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/** Accepts only JWTs signed with HMAC-SHA256 by this application that carry an expiry not yet past. */
@Component
public class JwtAccessTokenVerifier implements IAccessTokenVerifier {

    private final ISecretKeyStore keys;
    // No clock skew: this application both issues and verifies the tokens.
    private final JwtTimestampValidator timestamps = new JwtTimestampValidator(Duration.ZERO);

    public JwtAccessTokenVerifier(ISecretKeyStore keys, Clock clock) {
        this.keys = keys;
        timestamps.setClock(clock);
        timestamps.setAllowEmptyExpiryClaim(false);
    }

    @Override
    public Optional<AuthenticatedUser> verify(String accessToken) {
        // Built on each call so the key file is only created when a token is first handled.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(keys.key(ESecretKey.TOKEN_SIGNING))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        decoder.setJwtValidator(timestamps);

        try {
            return Optional.of(toUser(decoder.decode(accessToken)));
        } catch (JwtException rejected) {
            return Optional.empty();
        }
    }

    private static AuthenticatedUser toUser(Jwt token) {
        return new AuthenticatedUser(
            UUID.fromString(requiredClaim(token, JwtClaimNames.SUB)),
            UUID.fromString(requiredClaim(token, ETokenClaim.SESSION_ID.claimName())),
            ERole.valueOf(requiredClaim(token, ETokenClaim.ROLE.claimName())));
    }

    private static String requiredClaim(Jwt token, String name) {
        String value = token.getClaimAsString(name);
        if (value == null) {
            throw new BadJwtException("Missing claim: " + name);
        }
        return value;
    }
}
