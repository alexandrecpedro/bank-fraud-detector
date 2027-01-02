package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Authenticates the request from its API key. A missing or unknown key leaves the request anonymous,
 * so the authorization rules decide whether it is rejected.
 * <p>
 * Deliberately not a bean: Spring Boot would also register it as a servlet filter.
 */
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {
    public static final String API_KEY_HEADER = "X-API-Key";

    private final IApiKeyAuthenticator authenticator;

    public ApiKeyAuthenticationFilter(IApiKeyAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        this.authenticator.authenticate(request.getHeader(API_KEY_HEADER)).ifPresent(this::setAuthentication);
        filterChain.doFilter(request, response);
    }

    private void setAuthentication(ERole role) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new PreAuthenticatedAuthenticationToken(
            role.name(),
            null,
            List.of(new SimpleGrantedAuthority(RoleAuthorities.of(role)))
        ));
        SecurityContextHolder.setContext(context);
    }
}
