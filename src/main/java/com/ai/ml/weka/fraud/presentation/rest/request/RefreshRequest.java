package com.ai.ml.weka.fraud.presentation.rest.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Refresh token used to renew the access token")
public record RefreshRequest(
    @Schema(description = "Refresh token received at login")
    @NotBlank String refreshToken
) {
    @Override
    public String toString() {
        return "RefreshRequest[***]";
    }
}
