package com.ai.ml.weka.fraud.e2e;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.presentation.rest.response.TokenResponse;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import com.ai.ml.weka.fraud.support.TestUsers;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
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

import static org.assertj.core.api.Assertions.assertThat;

// An empty value keeps the developer profile even when .env or the shell activates prod
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.profiles.active=")
@AutoConfigureRestTestClient
@Import({TestcontainersConfiguration.class, TestUsers.class})
public class SecurityApiIT {
    private static final String UNLISTED = ApiPaths.FRAUD + "/unlisted";
    private static final String CHALLENGE = "Bearer";
    private static final String BEARER_PREFIX = CHALLENGE + " ";
    private static final String ACCESS_COOKIE = "access_token";
    private static final String REFRESH_COOKIE = "refresh_token";

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private TestUsers testUsers;

    @ParameterizedTest
    @ValueSource(strings = {ApiPaths.ACTUATOR_HEALTH, ApiPaths.API_DOCS, ApiPaths.SWAGGER_UI + "/index.html"})
    void allowsPublicPathsWithoutToken(String uri) {
        int status = this.restTestClient.get().uri(uri).exchange()
            .expectBody().returnResult().getStatus().value();

        assertThat(status).isNotIn(HttpStatus.UNAUTHORIZED.value(), HttpStatus.FORBIDDEN.value());
    }

    @ParameterizedTest
    @CsvSource({
        "POST, " + ApiPaths.PREDICTIONS,
        "GET, " + ApiPaths.ANALYSES,
        "POST, " + ApiPaths.TRAINING,
        "GET, " + ApiPaths.REPORT,
        "GET, " + ApiPaths.METRICS,
        "GET, " + UNLISTED
    })
    void rejectsRequestWithoutToken(HttpMethod method, String uri) {
        expectUnauthorized(this.restTestClient.method(method).uri(uri).exchange());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", BEARER_PREFIX + "unknown-token"})
    void rejectsInvalidToken(String authorization) {
        RestTestClient.RequestHeadersSpec<?> request = this.restTestClient.get().uri(ApiPaths.ANALYSES);
        if (authorization != null) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }

        expectUnauthorized(request.exchange());
    }

    @ParameterizedTest
    @CsvSource({
        "GET, " + ApiPaths.ANALYSES,
        "POST, " + ApiPaths.TRAINING,
        "GET, " + ApiPaths.REPORT,
        "GET, " + ApiPaths.METRICS
    })
    void forbidsClientOnAdminRoutes(HttpMethod method, String uri) {
        expectForbidden(method, uri, ERole.CLIENT);
    }

    @ParameterizedTest
    @CsvSource({"GET, " + UNLISTED, "GET, " + ApiPaths.PREDICTIONS})
    void deniesUnlistedRoutesEvenToAdmin(HttpMethod method, String uri) {
        expectForbidden(method, uri, ERole.ADMIN);
    }

    @ParameterizedTest
    @ValueSource(strings = {ApiPaths.ANALYSES, ApiPaths.METRICS})
    void allowsAdminOnAdminRoutes(String uri) {
        this.restTestClient.get().uri(uri)
            .header(HttpHeaders.AUTHORIZATION, this.testUsers.authorization(ERole.ADMIN))
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void renewsAccessTokenUsingOnlyTheRefreshCookie() {
        String refreshCookie = cookie(login(), REFRESH_COOKIE);

        EntityExchangeResult<byte[]> renewed = this.restTestClient.get().uri(ApiPaths.ANALYSES)
            .header(HttpHeaders.COOKIE, refreshCookie)
            .exchange()
            .expectStatus().isOk()
            .expectBody().returnResult();

        assertThat(cookie(renewed, ACCESS_COOKIE)).isNotBlank();
    }

    @Test
    void stopsRenewingAfterLogout() {
        EntityExchangeResult<TokenResponse> session = login();
        String refreshCookie = cookie(session, REFRESH_COOKIE);

        this.restTestClient.post().uri(ApiPaths.LOGOUT)
            .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + session.getResponseBody().accessToken())
            .exchange()
            .expectStatus().isNoContent();

        expectUnauthorized(this.restTestClient.get().uri(ApiPaths.ANALYSES)
            .header(HttpHeaders.COOKIE, refreshCookie)
            .exchange());
    }

    private EntityExchangeResult<TokenResponse> login() {
        return this.restTestClient.post().uri(ApiPaths.LOGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .body(this.testUsers.loginBody(ERole.ADMIN))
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

    private void expectForbidden(HttpMethod method, String uri, ERole role) {
        this.restTestClient.method(method).uri(uri)
            .header(HttpHeaders.AUTHORIZATION, this.testUsers.authorization(role))
            .exchange()
            .expectStatus().isForbidden()
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody().jsonPath("$.instance").isEqualTo(uri);
    }

    private static void expectUnauthorized(RestTestClient.ResponseSpec response) {
        response.expectStatus().isUnauthorized()
            .expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, CHALLENGE)
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }
}
