package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.application.port.in.IAccessTokenAuthentication;
import com.ai.ml.weka.fraud.domain.model.user.AuthenticatedUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class BearerTokenAuthenticationFilterTest {
    private static final String TOKEN = "access-token";

    private final AuthenticatedUser authenticatedUser = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), ERole.ADMIN);

    @Mock
    private IAccessTokenAuthentication accessTokenAuthentication;

    @InjectMocks
    private BearerTokenAuthenticationFilter bearerTokenAuthenticationFilter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer " + TOKEN, "bearer " + TOKEN, "BEARER   " + TOKEN + "  "})
    void shouldAuthenticateTheUserOfAValidToken(String header) throws ServletException, IOException {
        when(accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.of(authenticatedUser));

        doFilter(header);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal()).isEqualTo(authenticatedUser);
        assertThat(authentication.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly(ERole.ADMIN.authority());
    }

    @Test
    void shouldStayAnonymousWhenTheTokenIsRejected() throws ServletException, IOException {
        when(accessTokenAuthentication.authenticate(TOKEN)).thenReturn(Optional.empty());

        doFilter("Bearer " + TOKEN);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Bearer", "Bearer    ", "Bearer" + TOKEN, "Basic " + TOKEN, TOKEN})
    void shouldNotCheckRequestsWithoutABearerToken(String header) throws ServletException, IOException {
        doFilter(header);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(accessTokenAuthentication);
    }

    /** Also checks that the chain always goes on, leaving the rejection to the authorization rules. */
    private void doFilter(String header) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, header);
        }
        MockFilterChain filterChain = new MockFilterChain();

        bearerTokenAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

        assertThat(filterChain.getRequest()).isSameAs(request);
    }
}
