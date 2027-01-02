package com.ai.ml.weka.fraud.e2e;

import com.ai.ml.weka.fraud.application.port.in.IInitialAdminRegistration;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import com.ai.ml.weka.fraud.domain.model.user.PersonName;
import com.ai.ml.weka.fraud.domain.model.user.Username;
import com.ai.ml.weka.fraud.presentation.rest.response.TokenResponse;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestApiKeys;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// An empty value keeps the developer profile even when .env or the shell activates prod
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.profiles.active=")
@AutoConfigureRestTestClient
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class SecurityApiIT {
    private static final String PREDICTIONS = "/api/v1/fraud/predictions";
    private static final String ANALYSES = "/api/v1/fraud/analyses";
    private static final String TRAINING = "/api/v1/fraud/model/training";
    private static final String REPORT = "/api/v1/fraud/report";
    private static final String METRICS = "/actuator/metrics";
    private static final String UNLISTED = "/api/v1/fraud/unlisted";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String CHALLENGE = "Bearer";
    private static final String BEARER_PREFIX = CHALLENGE + " ";
    private static final String ACCESS_COOKIE = "access_token";
    private static final String REFRESH_COOKIE = "refresh_token";
    private static final String ADMIN_USERNAME = "e2e-admin";
    // Generated on each run, so no password is written in the code
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private IInitialAdminRegistration initialAdminRegistration;

    // Does nothing when an active admin already exists
    @BeforeEach
    void registerAdmin() {
        this.initialAdminRegistration.registerInitialAdmin(new NewUser(
            new PersonName("End to End Admin"),
            new Username(ADMIN_USERNAME),
            new Email("e2e-admin@example.com"),
            null,
            new Password(ADMIN_PASSWORD),
            ERole.ADMIN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/v3/api-docs", "/swagger-ui/index.html"})
    void allowsPublicPathsWithoutKey(String uri) {
        int status = this.restTestClient.get().uri(uri)
            .exchange()
            .expectBody()
            .returnResult()
            .getStatus()
            .value();

        assertThat(status).isNotIn(HttpStatus.UNAUTHORIZED.value(), HttpStatus.FORBIDDEN.value());
    }

    @ParameterizedTest
    @CsvSource({
        "POST, " + PREDICTIONS,
        "GET, " + ANALYSES,
        "POST, " + TRAINING,
        "GET, " + REPORT,
        "GET, " + METRICS,
        "GET, " + UNLISTED
    })
    void rejectsRequestWithoutKey(HttpMethod method, String uri) {
        expectUnauthorized(this.restTestClient.method(method).uri(uri).exchange());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "unknown-api-key"})
    void rejectsInvalidKey(String key) {
        expectUnauthorized(this.restTestClient.get().uri(ANALYSES)
            .headers(headers -> {
                if (key != null) {
                    headers.set(TestApiKeys.HEADER, key);
                }
            })
            .exchange());
    }

    @ParameterizedTest
    @CsvSource({
        "GET, " + ANALYSES,
        "POST, " + TRAINING,
        "GET, " + REPORT,
        "GET, " + METRICS
    })
    void forbidsClientOnAdminRoutes(HttpMethod method, String uri) {
        expectForbidden(method, uri, TestApiKeys.CLIENT);
    }

    @ParameterizedTest
    @CsvSource({
        "GET, " + UNLISTED,
        "GET, " + PREDICTIONS
    })
    void deniesUnlistedRoutesEvenToAdmin(HttpMethod method, String uri) {
        expectForbidden(method, uri, TestApiKeys.ADMIN);
    }

    @ParameterizedTest
    @ValueSource(strings = {ANALYSES, METRICS})
    void allowsAdminOnAdminRoutes(String uri) {
        this.restTestClient.get().uri(uri)
            .header(TestApiKeys.HEADER, TestApiKeys.ADMIN)
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void renewsAccessTokenUsingOnlyTheRefreshCookie() {
        String refreshCookie = cookie(login(), REFRESH_COOKIE);

        EntityExchangeResult<byte[]> renewed = this.restTestClient.get().uri(ANALYSES)
            .header(HttpHeaders.COOKIE, refreshCookie)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .returnResult();

        assertThat(cookie(renewed, ACCESS_COOKIE)).isNotBlank();
    }

    @Test
    void stopsRenewingAfterLogout() {
        EntityExchangeResult<TokenResponse> session = login();
        String refreshCookie = cookie(session, REFRESH_COOKIE);

        this.restTestClient.post().uri(LOGOUT)
            .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + session.getResponseBody().accessToken())
            .exchange()
            .expectStatus().isNoContent();

        expectUnauthorized(this.restTestClient.get().uri(ANALYSES)
            .header(HttpHeaders.COOKIE, refreshCookie)
            .exchange());
    }

    private EntityExchangeResult<TokenResponse> login() {
        return this.restTestClient.post().uri(LOGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD))
            .exchange()
            .expectStatus().isOk()
            .expectBody(TokenResponse.class)
            .returnResult();
    }

    // Returns the "name=value" pair of a cookie set by the response
    private static String cookie(EntityExchangeResult<?> result, String name) {
        return result.getResponseHeaders().getOrEmpty(HttpHeaders.SET_COOKIE).stream()
            .filter(header -> header.startsWith(name + "="))
            .map(header -> header.split(";", 2)[0])
            .findFirst()
            .orElseThrow(() -> new AssertionError("Cookie not set: " + name));
    }

    private void expectForbidden(HttpMethod method, String uri, String key) {
        this.restTestClient.method(method).uri(uri)
            .header(TestApiKeys.HEADER, key)
            .exchange()
            .expectStatus().isForbidden()
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("$.instance").isEqualTo(uri);
    }

    private static void expectUnauthorized(RestTestClient.ResponseSpec response) {
        response.expectStatus().isUnauthorized()
            .expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, CHALLENGE)
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }
}
