package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Keeps the session tokens in cookies that scripts cannot read, so the client
 * sends them back without handling them.
 */
@Component
public class SessionCookies {

    static final String ACCESS_TOKEN = "access_token";
    static final String REFRESH_TOKEN = "refresh_token";

    private static final String PATH = ApiPaths.API;
    private static final String SAME_SITE = "Strict";

    private final Clock clock;

    public SessionCookies(Clock clock) {
        this.clock = clock;
    }

    /** Each cookie lasts as long as the token it carries. */
    public void write(HttpServletResponse response, IssuedTokens tokens) {
        Instant now = clock.instant();
        add(response, ACCESS_TOKEN, tokens.accessToken(), Duration.between(now, tokens.accessExpiresAt()));
        add(response, REFRESH_TOKEN, tokens.refreshToken(), Duration.between(now, tokens.refreshExpiresAt()));
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS_TOKEN, "", Duration.ZERO);
        add(response, REFRESH_TOKEN, "", Duration.ZERO);
    }

    public Optional<String> accessToken(HttpServletRequest request) {
        return read(request, ACCESS_TOKEN);
    }

    public Optional<String> refreshToken(HttpServletRequest request) {
        return read(request, REFRESH_TOKEN);
    }

    private static Optional<String> read(HttpServletRequest request, String name) {
        return Optional.ofNullable(WebUtils.getCookie(request, name)).map(Cookie::getValue);
    }

    private static void add(HttpServletResponse response, String name, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(true)
            .sameSite(SAME_SITE)
            .path(PATH)
            .maxAge(maxAge)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
