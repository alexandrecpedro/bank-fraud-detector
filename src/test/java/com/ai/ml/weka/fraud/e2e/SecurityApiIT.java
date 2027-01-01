package com.ai.ml.weka.fraud.e2e;

import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestApiKeys;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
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
import org.springframework.test.web.servlet.client.RestTestClient;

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
    private static final String CHALLENGE = "Bearer";

    @Autowired
    private RestTestClient restTestClient;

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
