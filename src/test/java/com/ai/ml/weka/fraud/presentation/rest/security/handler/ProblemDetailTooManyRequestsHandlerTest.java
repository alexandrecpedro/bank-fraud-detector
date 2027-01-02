package com.ai.ml.weka.fraud.presentation.rest.security.handler;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

public class ProblemDetailTooManyRequestsHandlerTest {
    private final ProblemDetailTooManyRequestsHandler handler = new ProblemDetailTooManyRequestsHandler(
        new ProblemDetailWriter(JsonMapper.builder().build()));

    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", ApiPaths.LOGIN);

    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void writesTooManyRequestsProblem() throws Exception {
        handler.handle(request, response, Duration.ofSeconds(20));

        assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(response.getContentAsString())
            .contains(EErrorMessage.TOO_MANY_REQUESTS.message())
            .contains(ApiPaths.LOGIN);
    }

    @ParameterizedTest
    @CsvSource({ "PT20S, 20", "PT20.001S, 21", "PT0.5S, 1" })
    void roundsRetryAfterUpToWholeSeconds(Duration retryAfter, String expectedSeconds) throws Exception {
        handler.handle(request, response, retryAfter);

        assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo(expectedSeconds);
    }
}
