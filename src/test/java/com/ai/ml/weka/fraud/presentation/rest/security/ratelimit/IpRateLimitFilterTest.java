package com.ai.ml.weka.fraud.presentation.rest.security.ratelimit;

import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import com.ai.ml.weka.fraud.presentation.rest.security.handler.ProblemDetailTooManyRequestsHandler;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class IpRateLimitFilterTest {
    private static final String CLIENT_IP = "203.0.113.7";
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final IpRateLimitProperties PROPERTIES = new IpRateLimitProperties(Map.of(
        EIpRateLimitPolicy.LOGIN, new RateLimit(10, WINDOW),
        EIpRateLimitPolicy.SESSION, new RateLimit(30, WINDOW),
        EIpRateLimitPolicy.HEALTH, new RateLimit(60, WINDOW),
        EIpRateLimitPolicy.DEFAULT, new RateLimit(120, WINDOW)
    ));

    @Mock
    private IRateLimiter rateLimiter;

    @Mock
    private ProblemDetailTooManyRequestsHandler tooManyRequestsHandler;

    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain filterChain = new MockFilterChain();

    @ParameterizedTest
    @CsvSource({
        "POST, /api/v1/auth/login, LOGIN",
        "POST, /api/v1/auth/logout, SESSION",
        "GET, /actuator/health, HEALTH",
        "GET, /actuator/health/readiness, HEALTH",
        "GET, /api/v1/auth/login, DEFAULT",
        "POST, /api/v1/fraud/predictions, DEFAULT"
    })
    void countsTheRequestUnderThePolicyOfItsRoute(String method, String path, EIpRateLimitPolicy policy)
        throws ServletException, IOException {
        MockHttpServletRequest request = request(method, path);
        givenTheLimiterAnswers(policy, Duration.ZERO);

        filter().doFilter(request, this.response, this.filterChain);

        assertThat(this.filterChain.getRequest()).isSameAs(request);
        verifyNoInteractions(this.tooManyRequestsHandler);
    }

    @Test
    void rejectsTheRequestOverTheLimitWithoutCallingTheChain() throws ServletException, IOException {
        MockHttpServletRequest request = request("POST", "/api/v1/auth/login");
        Duration retryAfter = Duration.ofSeconds(20);
        givenTheLimiterAnswers(EIpRateLimitPolicy.LOGIN, retryAfter);

        filter().doFilter(request, this.response, this.filterChain);

        assertThat(this.filterChain.getRequest()).isNull();
        verify(this.tooManyRequestsHandler).handle(request, this.response, retryAfter);
    }

    private IpRateLimitFilter filter() {
        return new IpRateLimitFilter(this.rateLimiter, PROPERTIES, this.tooManyRequestsHandler);
    }

    private void givenTheLimiterAnswers(EIpRateLimitPolicy policy, Duration retryAfter) {
        when(this.rateLimiter.tryAcquire(policy.name() + ':' + CLIENT_IP, PROPERTIES.limitOf(policy)))
            .thenReturn(retryAfter);
    }

    private static MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(CLIENT_IP);
        return request;
    }
}
