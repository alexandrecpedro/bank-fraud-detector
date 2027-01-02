package com.ai.ml.weka.fraud.presentation.rest.exception;

import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.EmailNotChangedException;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.presentation.rest.security.handler.ProblemDetailAuthenticationEntryPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Stream;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ApiExceptionHandlerTest {
    private static final String PATH = "/failure";

    static Stream<Arguments> mappedExceptions() {
        return Stream.of(
            arguments(new InvalidCredentialsException(),
                HttpStatus.UNAUTHORIZED, EErrorMessage.INVALID_CREDENTIALS),
            arguments(new RoleNotAllowedException(),
                HttpStatus.FORBIDDEN, EErrorMessage.OPERATION_NOT_ALLOWED),
            arguments(new DuplicateUserException(),
                HttpStatus.CONFLICT, EErrorMessage.USER_NOT_REGISTERED),
            arguments(new EmailNotChangedException(),
                HttpStatus.CONFLICT, EErrorMessage.EMAIL_NOT_CHANGED)
        );
    }

    @ParameterizedTest
    @MethodSource("mappedExceptions")
    void answersWithTheStatusAndMessageOfTheException(
        RuntimeException exception, HttpStatus expectedStatus, EErrorMessage errorMessage
    ) throws Exception {
        mockMvcThrowing(exception).perform(get(PATH))
            .andExpect(status().is(expectedStatus.value()))
            .andExpect(jsonPath("$.detail").value(errorMessage.message()));
    }

    @Test
    void sendsTheBearerChallengeWhenCredentialsAreRejected() throws Exception {
        mockMvcThrowing(new InvalidCredentialsException()).perform(get(PATH))
            .andExpect(header().string(
                HttpHeaders.WWW_AUTHENTICATE, ProblemDetailAuthenticationEntryPoint.CHALLENGE));
    }

    private static MockMvc mockMvcThrowing(RuntimeException exception) {
        return MockMvcBuilders.standaloneSetup(new FailingController(exception))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();
    }

    @RestController
    static class FailingController {
        private final RuntimeException exception;

        FailingController(RuntimeException exception) {
            this.exception = exception;
        }

        @GetMapping(PATH)
        void fail() {
            throw exception;
        }
    }
}
