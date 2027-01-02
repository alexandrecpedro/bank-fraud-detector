package com.ai.ml.weka.fraud.presentation.rest.security.config;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.ApiKeyAuthenticationFilter;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.BearerTokenAuthenticationFilter;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.IApiKeyAuthenticator;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.RoleAuthorities;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.SessionCookies;
import com.ai.ml.weka.fraud.presentation.rest.security.handler.ProblemDetailTooManyRequestsHandler;
import com.ai.ml.weka.fraud.presentation.rest.security.ratelimit.IpRateLimitFilter;
import com.ai.ml.weka.fraud.presentation.rest.security.ratelimit.IpRateLimitProperties;
import jakarta.servlet.DispatcherType;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutFilter;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(IpRateLimitProperties.class)
public class SecurityConfig {
    private static final String ANY_SUBPATH = "/**";

    private static final String[] PUBLIC_PATHS = {
        ApiPaths.HEALTH,
        ApiPaths.SWAGGER_UI_PAGE,
        ApiPaths.SWAGGER_UI + ANY_SUBPATH,
        ApiPaths.API_DOCS + ANY_SUBPATH
    };

    /** Protected routes and the roles that may call them; anything not listed here or above is denied. */
    private static final List<AccessRule> ACCESS_RULES = List.of(
        new AccessRule(HttpMethod.POST, List.of(ERole.CLIENT, ERole.ADMIN),
            ApiPaths.PREDICTIONS,
            ApiPaths.LOGOUT),
        new AccessRule(null, List.of(ERole.ADMIN),
            ApiPaths.ANALYSES + ANY_SUBPATH,
            ApiPaths.MODEL + ANY_SUBPATH,
            ApiPaths.REPORT,
            ApiPaths.METRICS + ANY_SUBPATH)
    );

    @Bean
    public SecurityFilterChain apiSecurityFilterChain(
        HttpSecurity httpSecurity,
        IApiKeyAuthenticator apiKeyAuthenticator,
        IAccessTokenAuthentication accessTokenAuthentication,
        IAuthentication authentication,
        SessionCookies sessionCookies,
        IRateLimiter requestRateLimiter,
        IpRateLimitProperties ipRateLimitProperties,
        ProblemDetailTooManyRequestsHandler tooManyRequestsHandler,
        AuthenticationEntryPoint authenticationEntryPoint,
        AccessDeniedHandler accessDeniedHandler
    ) {
        return httpSecurity
            // No CSRF token: the session cookies are SameSite=Strict, so the browser never sends them on a
            // cross-site request, and it never sends the API key or Bearer headers by itself.
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .sessionManagement(
                session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            // Runs before both authentication filters, so a blocked client costs no credential check.
            .addFilterBefore(
                new IpRateLimitFilter(requestRateLimiter, ipRateLimitProperties, tooManyRequestsHandler),
                LogoutFilter.class
            )
            .addFilterBefore(
                new ApiKeyAuthenticationFilter(apiKeyAuthenticator), AnonymousAuthenticationFilter.class
            )
            .addFilterBefore(
                new BearerTokenAuthenticationFilter(accessTokenAuthentication, authentication, sessionCookies),
                AnonymousAuthenticationFilter.class
            )
            .exceptionHandling(
                handling -> handling
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
            )
            .authorizeHttpRequests(
                requests -> {
                    // The error dispatch must keep the original status (404, 500) instead of becoming 401 or 403.
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    requests.requestMatchers(PUBLIC_PATHS).permitAll();
                    // Called before the user holds any token: the credentials go in the body.
                    requests.requestMatchers(HttpMethod.POST, ApiPaths.LOGIN).permitAll();
                    ACCESS_RULES.forEach(rule -> requests
                        .requestMatchers(rule.method(), rule.paths())
                        .hasAnyAuthority(rule.authorities()));
                    requests.anyRequest().denyAll();
                }
            )
            .build();
    }

    /** A {@code null} method matches every HTTP method. */
    private record AccessRule(@Nullable HttpMethod method, List<ERole> roles, String... paths) {
        String[] authorities() {
            return roles.stream().map(RoleAuthorities::of).toArray(String[]::new);
        }
    }
}
