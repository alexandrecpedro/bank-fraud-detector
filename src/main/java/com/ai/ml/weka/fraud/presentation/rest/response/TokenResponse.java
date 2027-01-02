package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import java.time.Instant;

@Schema(description = "Tokens of an authenticated session")
public record TokenResponse(
    @Schema(description = "Type of the access token", example = "Bearer")
    String tokenType,

    @Schema(description = "Access token sent in the Authorization header")
    String accessToken,

    @Schema(description = "Instant the access token expires")
    Instant accessExpiresAt,

    @Schema(description = "Token used to renew the access token")
    String refreshToken,

    @Schema(description = "Instant the session expires")
    Instant refreshExpiresAt
) {
    public static TokenResponse from(IssuedTokens tokens) {
        return new TokenResponse(
            OAuth2AccessToken.TokenType.BEARER.getValue(),
            tokens.accessToken(),
            tokens.accessExpiresAt(),
            tokens.refreshToken(),
            tokens.refreshExpiresAt()
        );
    }

    @Override
    public String toString() {
        return "TokenResponse[***]";
    }
}
