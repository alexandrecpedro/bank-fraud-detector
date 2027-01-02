package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Authenticates the request from its access token, sent as a Bearer header or as a cookie. When that token is
 * missing or no longer accepted, the refresh token cookie issues a new one without any action from the user.
 * A request that neither token authenticates stays anonymous, so the authorization rules decide whether it is
 * rejected.
 * <p>
 * Deliberately not a bean: Spring Boot would also register it as a servlet filter.
 */
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final IAccessTokenAuthentication accessTokenAuthentication;
    private final IAuthentication authentication;
    private final SessionCookies sessionCookies;

    public BearerTokenAuthenticationFilter(
        IAccessTokenAuthentication accessTokenAuthentication,
        IAuthentication authentication,
        SessionCookies sessionCookies
    ) {
        this.accessTokenAuthentication = accessTokenAuthentication;
        this.authentication = authentication;
        this.sessionCookies = sessionCookies;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        accessToken(request)
            .flatMap(this.accessTokenAuthentication::authenticate)
            .or(() -> renew(request, response))
            .ifPresent(this::setAuthentication);
        filterChain.doFilter(request, response);
    }

    private Optional<String> accessToken(HttpServletRequest request) {
        return bearerToken(request).or(() -> this.sessionCookies.accessToken(request));
    }

    private Optional<AuthenticatedUser> renew(HttpServletRequest request, HttpServletResponse response) {
        return this.sessionCookies.refreshToken(request)
            .flatMap(this::refresh)
            .flatMap(tokens -> {
                this.sessionCookies.write(response, tokens);
                return this.accessTokenAuthentication.authenticate(tokens.accessToken());
            });
    }

    private Optional<IssuedTokens> refresh(String refreshToken) {
        try {
            return Optional.of(this.authentication.refresh(refreshToken));
        } catch (InvalidCredentialsException _) {
            return Optional.empty();
        }
    }

    /** The authentication scheme is case-insensitive (RFC 7235). */
    private static Optional<String> bearerToken(HttpServletRequest request) {
        return Optional.ofNullable(request.getHeader(HttpHeaders.AUTHORIZATION))
            .filter(header -> header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length()))
            .map(header -> header.substring(BEARER_PREFIX.length()).strip())
            .filter(token -> !token.isEmpty());
    }

    private void setAuthentication(AuthenticatedUser user) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new PreAuthenticatedAuthenticationToken(
            user, null, List.of(new SimpleGrantedAuthority(RoleAuthorities.of(user.role())))));
        SecurityContextHolder.setContext(context);
    }
}
