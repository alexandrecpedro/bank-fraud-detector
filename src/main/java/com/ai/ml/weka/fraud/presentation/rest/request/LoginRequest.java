package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.user.Credentials;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credentials used to log in")
public record LoginRequest(
    @Schema(description = "Username")
    @NotBlank String username,

    @Schema(description = "Password", format = "password")
    @NotBlank String password
) {
    public Credentials toCredentials() {
        return new Credentials(username, password);
    }

    @Override
    public String toString() {
        return "LoginRequest[***]";
    }
}
