package com.ai.ml.weka.fraud.e2e;

import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
@ActiveProfiles("prod")
class ProductionProfileIT {
    private static final String LIVENESS = "/actuator/health/liveness";

    @Autowired
    private RestTestClient restTestClient;

    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/swagger-ui.html", "/swagger-ui/index.html"})
    void doesNotExposeApiDocumentation(String uri) {
        this.restTestClient.get().uri(uri)
            .exchange()
            .expectStatus().isNotFound();
    }

    @Test
    void keepsHealthPublic() {
        this.restTestClient.get().uri(LIVENESS)
            .exchange()
            .expectStatus().isOk();
    }
}
