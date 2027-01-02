package com.ai.ml.weka.fraud.presentation.rest.security.handler;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Answers 401 when the credentials are missing or invalid. */
@Component
public class ProblemDetailAuthenticationEntryPoint implements AuthenticationEntryPoint {
    /** Value of the WWW-Authenticate header sent with every 401 response. */
    public static final String CHALLENGE = "Bearer";

    private static final Logger log = LoggerFactory.getLogger(ProblemDetailAuthenticationEntryPoint.class);

    private final ProblemDetailWriter problemDetailWriter;

    ProblemDetailAuthenticationEntryPoint(ProblemDetailWriter problemDetailWriter) {
        this.problemDetailWriter = problemDetailWriter;
    }

    @Override
    public void commence(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                         @NonNull AuthenticationException authException) throws IOException {
        log.warn("Unauthenticated request: {} {}", request.getMethod(), request.getRequestURI());
        // A 401 response must carry a challenge (RFC 9110)
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, CHALLENGE);
        this.problemDetailWriter.write(request, response,
            HttpStatus.UNAUTHORIZED, EErrorMessage.AUTHENTICATION_REQUIRED.message());
    }
}
