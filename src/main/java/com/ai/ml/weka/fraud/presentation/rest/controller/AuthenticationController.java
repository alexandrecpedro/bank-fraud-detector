package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.documentation.SecuritySchemes;
import com.ai.ml.weka.fraud.presentation.rest.request.LoginRequest;
import com.ai.ml.weka.fraud.presentation.rest.request.RefreshRequest;
import com.ai.ml.weka.fraud.presentation.rest.response.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Login, token renewal and logout")
@RestController
@RequestMapping(path = AuthenticationController.PATH)
public class AuthenticationController {
    static final String PATH = "/api/v1/auth";
    static final String LOGIN = "/login";
    static final String REFRESH = "/refresh";
    static final String LOGOUT = "/logout";

    private final IAuthentication authentication;

    public AuthenticationController(IAuthentication authentication) {
        this.authentication = authentication;
    }

    @Operation(summary = "Log in with username and password")
    @ApiResponse(responseCode = "200", description = "Session opened", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.Unauthorized
    @PostMapping(path = LOGIN)
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return TokenResponse.from(this.authentication.login(request.toCredentials()));
    }

    @Operation(summary = "Renew the access token of a session")
    @ApiResponse(responseCode = "200", description = "Access token renewed", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.Unauthorized
    @PostMapping(path = REFRESH)
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return TokenResponse.from(this.authentication.refresh(request.refreshToken()));
    }

    @Operation(summary = "End the current session")
    @ApiResponse(responseCode = "204", description = "Session ended")
    @SecurityRequirement(name = SecuritySchemes.BEARER)
    @ProblemResponses.Unauthorized
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping(path = LOGOUT)
    public void logout(@AuthenticationPrincipal AuthenticatedUser user) {
        this.authentication.logout(user.sessionId());
    }
}
