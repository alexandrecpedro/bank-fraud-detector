package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

public class SessionCookiesTest {
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REFRESH_LIFETIME = Duration.ofHours(4);
    private static final IssuedTokens TOKENS = new IssuedTokens(
        "access-value", NOW.plus(ACCESS_LIFETIME),
        "refresh-value", NOW.plus(REFRESH_LIFETIME)
    );

    private final SessionCookies cookies = new SessionCookies(Clock.fixed(NOW, ZoneOffset.UTC));
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void writesEachTokenForAsLongAsItLasts() {
        cookies.write(response, TOKENS);

        assertCookie(SessionCookies.ACCESS_TOKEN, TOKENS.accessToken(), ACCESS_LIFETIME);
        assertCookie(SessionCookies.REFRESH_TOKEN, TOKENS.refreshToken(), REFRESH_LIFETIME);
    }

    @Test
    void expiresBothCookiesOnClear() {
        cookies.clear(response);

        assertCookie(SessionCookies.ACCESS_TOKEN, "", Duration.ZERO);
        assertCookie(SessionCookies.REFRESH_TOKEN, "", Duration.ZERO);
    }

    @Test
    void readsTheTokensSentBack() {
        request.setCookies(
            new Cookie(SessionCookies.ACCESS_TOKEN, TOKENS.accessToken()),
            new Cookie(SessionCookies.REFRESH_TOKEN, TOKENS.refreshToken())
        );

        assertThat(cookies.accessToken(request)).contains(TOKENS.accessToken());
        assertThat(cookies.refreshToken(request)).contains(TOKENS.refreshToken());
    }

    @Test
    void findsNoTokenWithoutCookies() {
        assertThat(cookies.accessToken(request)).isEmpty();
        assertThat(cookies.refreshToken(request)).isEmpty();
    }

    private void assertCookie(String name, String value, Duration maxAge) {
        MockCookie cookie = (MockCookie) response.getCookie(name);

        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isEqualTo(value);
        assertThat(cookie.getMaxAge()).isEqualTo(maxAge.toSeconds());
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getPath()).isEqualTo("/api");
    }
}
