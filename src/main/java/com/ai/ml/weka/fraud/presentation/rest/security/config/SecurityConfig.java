package com.ai.ml.weka.fraud.presentation.rest.security.config;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.ApiKeyAuthenticationFilter;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.BearerTokenAuthenticationFilter;
import com.ai.ml.weka.fraud.presentation.rest.security.authentication.IApiKeyAuthenticator;
import jakarta.servlet.DispatcherType;
import org.jspecify.annotations.Nullable;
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

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final String[] PUBLIC_PATHS = {
        "/actuator/health/**",
        "/swagger-ui.html",
        "/swagger-ui/**",
        "/v3/api-docs/**"
    };

    /** Called before the user holds a valid access token: the credentials or the refresh token go in the body. */
    private static final String[] PUBLIC_POST_PATHS = {
        "/api/v1/auth/login",
        "/api/v1/auth/refresh"
    };

    /** Protected routes and the roles that may call them; anything not listed here or above is denied. */
    private static final List<AccessRule> ACCESS_RULES = List.of(
        new AccessRule(HttpMethod.POST, List.of(ERole.CLIENT, ERole.ADMIN),
            "/api/v1/fraud/predictions",
            "/api/v1/auth/logout"),
        new AccessRule(null, List.of(ERole.ADMIN),
            "/api/v1/fraud/analyses/**",
            "/api/v1/fraud/model/**",
            "/api/v1/fraud/report",
            "/actuator/metrics/**")
    );

    @Bean
    public SecurityFilterChain apiSecurityFilterChain(
        HttpSecurity httpSecurity,
        IApiKeyAuthenticator apiKeyAuthenticator,
        IAccessTokenAuthentication accessTokenAuthentication,
        AuthenticationEntryPoint authenticationEntryPoint,
        AccessDeniedHandler accessDeniedHandler
    ) {
        return httpSecurity
            // CSRF needs a credential the browser sends by itself; the API key and Bearer headers are never sent that way.
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .sessionManagement(
                session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(
                new ApiKeyAuthenticationFilter(apiKeyAuthenticator), AnonymousAuthenticationFilter.class
            )
            .addFilterBefore(
                new BearerTokenAuthenticationFilter(accessTokenAuthentication),
                AnonymousAuthenticationFilter.class
            )
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler))
            .authorizeHttpRequests(
                requests -> {
                    // The error dispatch must keep the original status (404, 500) instead of becoming 401 or 403.
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    requests.requestMatchers(PUBLIC_PATHS).permitAll();
                    requests.requestMatchers(HttpMethod.POST, PUBLIC_POST_PATHS).permitAll();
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
            return roles.stream().map(ERole::authority).toArray(String[]::new);
        }
    }
}
