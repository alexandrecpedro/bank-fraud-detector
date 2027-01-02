package com.ai.ml.weka.fraud.presentation.rest.security.handler;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;

/** Answers 429 when a client exceeds its request limit. */
@Component
public class ProblemDetailTooManyRequestsHandler {
    private static final Logger log = LoggerFactory.getLogger(ProblemDetailTooManyRequestsHandler.class);

    private final ProblemDetailWriter problemDetailWriter;

    ProblemDetailTooManyRequestsHandler(ProblemDetailWriter problemDetailWriter) {
        this.problemDetailWriter = problemDetailWriter;
    }

    public void handle(
        HttpServletRequest request,
        HttpServletResponse response,
        Duration retryAfter
    ) throws IOException {
        log.warn("Rate limit exceeded: {} {}", request.getMethod(), request.getRequestURI());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(roundedUpSeconds(retryAfter)));
        this.problemDetailWriter.write(request, response,
            HttpStatus.TOO_MANY_REQUESTS, EErrorMessage.TOO_MANY_REQUESTS.message());
    }

    // Retry-After takes whole seconds; rounding down would invite a retry that is still blocked
    private static long roundedUpSeconds(Duration duration) {
        return duration.plusSeconds(1).minusNanos(1).toSeconds();
    }
}
