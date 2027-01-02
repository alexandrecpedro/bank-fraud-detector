package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.documentation.SecuritySchemes;
import com.ai.ml.weka.fraud.presentation.rest.request.LoginRequest;
import com.ai.ml.weka.fraud.presentation.rest.response.TokenResponse;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.SessionCookies;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Login and logout; the session is renewed automatically")
@RestController
@RequestMapping(path = AuthenticationController.PATH)
public class AuthenticationController {
    static final String PATH = "/api/v1/auth";
    static final String LOGIN = "/login";
    static final String LOGOUT = "/logout";

    private final IAuthentication authentication;
    private final SessionCookies sessionCookies;

    public AuthenticationController(IAuthentication authentication, SessionCookies sessionCookies) {
        this.authentication = authentication;
        this.sessionCookies = sessionCookies;
    }

    @Operation(summary = "Log in with username and password")
    @ApiResponse(responseCode = "200", description = "Session opened and session cookies set",
        useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.Unauthorized
    @PostMapping(path = LOGIN)
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        IssuedTokens tokens = this.authentication.login(request.toCredentials());
        this.sessionCookies.write(response, tokens);
        return TokenResponse.from(tokens);
    }

    @Operation(summary = "End the current session")
    @ApiResponse(responseCode = "204", description = "Session ended and session cookies removed")
    @SecurityRequirement(name = SecuritySchemes.BEARER)
    @ProblemResponses.Unauthorized
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping(path = LOGOUT)
    public void logout(@AuthenticationPrincipal AuthenticatedUser user, HttpServletResponse response) {
        this.authentication.logout(user.sessionId());
        this.sessionCookies.clear(response);
    }
}
