package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import java.time.Instant;

@Schema(description = "Access token of an authenticated session; the session is renewed through cookies")
public record TokenResponse(
    @Schema(description = "Type of the access token", example = "Bearer")
    String tokenType,

    @Schema(description = "Access token sent in the Authorization header")
    String accessToken,

    @Schema(description = "Instant the access token expires")
    Instant accessExpiresAt
) {
    public static TokenResponse from(IssuedTokens tokens) {
        return new TokenResponse(
            OAuth2AccessToken.TokenType.BEARER.getValue(),
            tokens.accessToken(),
            tokens.accessExpiresAt()
        );
    }

    @Override
    public String toString() {
        return "TokenResponse[***]";
    }
}
