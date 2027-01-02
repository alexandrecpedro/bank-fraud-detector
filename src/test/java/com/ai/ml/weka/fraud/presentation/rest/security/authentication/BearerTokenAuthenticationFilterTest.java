package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.IssuedTokens;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class BearerTokenAuthenticationFilterTest {

    private static final String TOKEN = "access-token";
    private static final String RENEWED_TOKEN = "renewed-access-token";
    private static final String REFRESH_TOKEN = "refresh-token";
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");

    private final AuthenticatedUser authenticatedUser =
        new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), ERole.ADMIN);

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Mock
    private IAccessTokenAuthentication accessTokenAuthentication;

    @Mock
    private IAuthentication authentication;

    private BearerTokenAuthenticationFilter bearerTokenAuthenticationFilter;

    @BeforeEach
    void createFilter() {
        SessionCookies sessionCookies = new SessionCookies(Clock.fixed(NOW, ZoneOffset.UTC));
        this.bearerTokenAuthenticationFilter =
            new BearerTokenAuthenticationFilter(this.accessTokenAuthentication, this.authentication, sessionCookies);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer " + TOKEN, "bearer " + TOKEN, "BEARER   " + TOKEN + "  "})
    void shouldAuthenticateTheUserOfAValidToken(String header) throws ServletException, IOException {
        when(this.accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.of(authenticatedUser));
        request.addHeader(HttpHeaders.AUTHORIZATION, header);

        doFilter();

        assertAuthenticated();
        verifyNoInteractions(this.authentication);
    }

    @Test
    void shouldAuthenticateTheUserOfTheAccessTokenCookie() throws ServletException, IOException {
        when(this.accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.of(authenticatedUser));
        request.setCookies(
            new Cookie(SessionCookies.ACCESS_TOKEN, TOKEN),
            new Cookie(SessionCookies.REFRESH_TOKEN, REFRESH_TOKEN)
        );

        doFilter();

        assertAuthenticated();
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        verifyNoInteractions(this.authentication);
    }

    @Test
    void shouldRenewTheSessionWhenThereIsNoAccessToken() throws ServletException, IOException {
        when(this.authentication.refresh(REFRESH_TOKEN)).thenReturn(renewedTokens());
        when(this.accessTokenAuthentication.authenticate(RENEWED_TOKEN)).thenReturn(Optional.of(authenticatedUser));
        request.setCookies(new Cookie(SessionCookies.REFRESH_TOKEN, REFRESH_TOKEN));

        doFilter();

        assertAuthenticated();
        assertRenewedCookies();
    }

    @Test
    void shouldRenewTheSessionWhenTheAccessTokenIsRejected() throws ServletException, IOException {
        when(this.accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.empty());
        when(this.authentication.refresh(REFRESH_TOKEN)).thenReturn(renewedTokens());
        when(this.accessTokenAuthentication.authenticate(RENEWED_TOKEN)).thenReturn(Optional.of(authenticatedUser));
        request.setCookies(
            new Cookie(SessionCookies.ACCESS_TOKEN, TOKEN),
            new Cookie(SessionCookies.REFRESH_TOKEN, REFRESH_TOKEN)
        );

        doFilter();

        assertAuthenticated();
        assertRenewedCookies();
    }

    @Test
    void shouldStayAnonymousWhenTheRefreshTokenIsRejected() throws ServletException, IOException {
        when(this.authentication.refresh(REFRESH_TOKEN)).thenThrow(new InvalidCredentialsException());
        request.setCookies(new Cookie(SessionCookies.REFRESH_TOKEN, REFRESH_TOKEN));

        doFilter();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        verifyNoInteractions(this.accessTokenAuthentication);
    }

    @Test
    void shouldStayAnonymousWhenTheTokenIsRejected() throws ServletException, IOException {
        when(this.accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.empty());
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN);

        doFilter();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(this.authentication);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Bearer", "Bearer    ", "Bearer" + TOKEN, "Basic " + TOKEN, TOKEN})
    void shouldNotCheckRequestsWithoutABearerToken(String header) throws ServletException, IOException {
        if (header != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, header);
        }

        doFilter();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(this.accessTokenAuthentication, this.authentication);
    }

    private IssuedTokens renewedTokens() {
        return new IssuedTokens(
            RENEWED_TOKEN, NOW.plus(Duration.ofMinutes(15)),
            REFRESH_TOKEN, NOW.plus(Duration.ofHours(4))
        );
    }

    /** Also checks that the chain always goes on, leaving the rejection to the authorization rules. */
    private void doFilter() throws ServletException, IOException {
        MockFilterChain filterChain = new MockFilterChain();
        this.bearerTokenAuthenticationFilter.doFilter(request, response, filterChain);
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    private void assertAuthenticated() {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        assertThat(current).isNotNull();
        assertThat(current.isAuthenticated()).isTrue();
        assertThat(current.getPrincipal()).isEqualTo(authenticatedUser);
        assertThat(current.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly(RoleAuthorities.of(ERole.ADMIN));
    }

    private void assertRenewedCookies() {
        assertThat(response.getCookie(SessionCookies.ACCESS_TOKEN))
            .extracting(Cookie::getValue)
            .isEqualTo(RENEWED_TOKEN);
        assertThat(response.getCookie(SessionCookies.REFRESH_TOKEN))
            .extracting(Cookie::getValue)
            .isEqualTo(REFRESH_TOKEN);
    }
}
