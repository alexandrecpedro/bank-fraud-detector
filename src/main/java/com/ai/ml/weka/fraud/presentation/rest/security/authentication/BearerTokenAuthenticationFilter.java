package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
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
 * Authenticates the request from its access token. A missing, invalid or expired token, or one whose
 * session has ended, leaves the request anonymous, so the authorization rules decide whether it is rejected.
 * <p>
 * Deliberately not a bean: Spring Boot would also register it as a servlet filter.
 */
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {
    private static final String BEARER_PREFIX = "Bearer ";

    private final IAccessTokenAuthentication accessTokenAuthentication;

    public BearerTokenAuthenticationFilter(IAccessTokenAuthentication accessTokenAuthentication) {
        this.accessTokenAuthentication = accessTokenAuthentication;
    }

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        bearerToken(request)
            .flatMap(this.accessTokenAuthentication::authenticate)
            .ifPresent(this::setAuthentication);
        filterChain.doFilter(request, response);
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
            user, null, List.of(new SimpleGrantedAuthority(user.role().authority()))));
        SecurityContextHolder.setContext(context);
    }
}
