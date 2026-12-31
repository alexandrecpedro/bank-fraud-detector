package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IAccessTokenIssuer;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** JWT signed with HMAC-SHA256. It carries only identifiers and the role, never personal data. */
@Component
public class JwtAccessTokenIssuer implements IAccessTokenIssuer {

    private static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;

    private final ISecretKeyStore keys;

    public JwtAccessTokenIssuer(ISecretKeyStore keys) {
        this.keys = keys;
    }

    @Override
    public String issue(ApiUser user, UUID sessionId, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(user.id().toString())
            .claim(ETokenClaim.SESSION_ID.claimName(), sessionId.toString())
            .claim(ETokenClaim.ROLE.claimName(), user.role().name())
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .build();

        // Built on each call so the key file is only created when a token is first needed.
        NimbusJwtEncoder encoder = NimbusJwtEncoder.withSecretKey(keys.key(ESecretKey.TOKEN_SIGNING))
            .algorithm(ALGORITHM)
            .build();

        return encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(ALGORITHM).build(), claims))
            .getTokenValue();
    }
}
