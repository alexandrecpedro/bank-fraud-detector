package com.ai.ml.weka.fraud.presentation.rest.security.ratelimit;

import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import com.ai.ml.weka.fraud.presentation.rest.security.handler.ProblemDetailTooManyRequestsHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

/**
 * Limits the requests of each IP address before they are authenticated. The address is the one of the
 * connection: {@code X-Forwarded-For} is ignored, since any client can forge it.
 * <p>
 * Deliberately not a bean: Spring Boot would also register it as a servlet filter.
 */
public class IpRateLimitFilter extends OncePerRequestFilter {

    /** Routes with a limit of their own; every other request falls under {@link EIpRateLimitPolicy#DEFAULT}. */
    private static final List<Route> ROUTES = List.of(
        new Route(pathPattern(HttpMethod.POST, ApiPaths.LOGIN), EIpRateLimitPolicy.LOGIN),
        new Route(pathPattern(HttpMethod.POST, ApiPaths.LOGOUT), EIpRateLimitPolicy.SESSION),
        new Route(pathPattern(ApiPaths.HEALTH), EIpRateLimitPolicy.HEALTH)
    );

    private final IRateLimiter rateLimiter;
    private final IpRateLimitProperties properties;
    private final ProblemDetailTooManyRequestsHandler tooManyRequestsHandler;

    public IpRateLimitFilter(
        IRateLimiter rateLimiter,
        IpRateLimitProperties properties,
        ProblemDetailTooManyRequestsHandler tooManyRequestsHandler
    ) {
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.tooManyRequestsHandler = tooManyRequestsHandler;
    }

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        EIpRateLimitPolicy policy = policyOf(request);
        String key = policy.name() + ':' + request.getRemoteAddr();
        Duration retryAfter = this.rateLimiter.tryAcquire(key, this.properties.limitOf(policy));
        if (retryAfter.isZero()) {
            filterChain.doFilter(request, response);
        } else {
            this.tooManyRequestsHandler.handle(request, response, retryAfter);
        }
    }

    private static EIpRateLimitPolicy policyOf(HttpServletRequest request) {
        return ROUTES.stream()
            .filter(route -> route.matcher().matches(request))
            .map(Route::policy)
            .findFirst()
            .orElse(EIpRateLimitPolicy.DEFAULT);
    }

    private record Route(RequestMatcher matcher, EIpRateLimitPolicy policy) {
    }
}
