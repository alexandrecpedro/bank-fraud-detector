package com.ai.ml.weka.fraud.presentation.rest.exception;

import com.ai.ml.weka.fraud.domain.exception.*;
import com.ai.ml.weka.fraud.presentation.rest.security.handler.ProblemDetailAuthenticationEntryPoint;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.*;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
        @NonNull MethodArgumentNotValidException ex, @NonNull HttpHeaders httpHeaders,
        @NonNull HttpStatusCode httpStatusCode, @NonNull WebRequest webRequest
    ) {
        List<String> errorMessages = ex.getBindingResult().getFieldErrors().stream()
            .map(ApiExceptionHandler::toErrorMessage)
            .toList();
        log.warn("Request validation failed: {}", errorMessages);

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            httpStatusCode, EErrorMessage.INVALID_REQUEST.message()
        );
        problemDetail.setProperty("errorMessages", errorMessages);
        return handleExceptionInternal(ex, problemDetail, httpHeaders,
            httpStatusCode, webRequest);
    }

    private static String toErrorMessage(FieldError fieldError) {
        // A binding failure carries Spring's internal conversion message
        String message = fieldError.isBindingFailure()
            ? EErrorMessage.INVALID_VALUE.message()
            : fieldError.getDefaultMessage();
        return fieldError.getField() + ": " + message;
    }

    @ExceptionHandler({AnalysisNotFoundException.class, ModelEvaluationNotFoundException.class})
    public ProblemDetail handleResourceNotFound(RuntimeException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ProblemDetail handleInvalidRequest(InvalidRequestException ex) {
        log.warn("Invalid request: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ProblemDetail> handleInvalidCredentials(InvalidCredentialsException ex) {
        log.warn("Authentication rejected: {}", ex.getMessage());
        // A 401 response must carry a challenge (RFC 9110)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .header(HttpHeaders.WWW_AUTHENTICATE, ProblemDetailAuthenticationEntryPoint.CHALLENGE)
            .body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage()));
    }

    @ExceptionHandler(RoleNotAllowedException.class)
    public ProblemDetail handleRoleNotAllowed(RoleNotAllowedException ex) {
        log.warn("Operation denied: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler({DuplicateUserException.class, EmailNotChangedException.class})
    public ProblemDetail handleUserDataConflict(RuntimeException ex) {
        log.warn("User data conflict: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ModelNotReadyException.class)
    public ProblemDetail handleModelNotReady(ModelNotReadyException ex) {
        log.warn("Service not ready: {}", ex.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, EErrorMessage.SERVICE_NOT_READY);
    }

    @ExceptionHandler(TrainingInProgressException.class)
    public ProblemDetail handleTrainingInProgress(TrainingInProgressException ex) {
        log.warn("Training rejected: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ProblemDetail handleDatabaseUnavailable(RuntimeException ex) {
        log.error("Database unavailable!", ex);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, EErrorMessage.SERVICE_UNAVAILABLE);
    }

    // A connection closed by the database surfaces as a generic JPA error
    @ExceptionHandler(JpaSystemException.class)
    public ProblemDetail handleJpaFailure(JpaSystemException ex) {
        return isConnectionLost(ex.getMostSpecificCause())
            ? handleDatabaseUnavailable(ex)
            : handleUnexpected(ex);
    }

    private static boolean isConnectionLost(Throwable cause) {
        // SQLState classes: 08 = connection exception, 57P = server shutdown
        return cause instanceof SQLException sqlException
            && sqlException.getSQLState() != null
            && (sqlException.getSQLState().startsWith("08")
            || sqlException.getSQLState().startsWith("57P"));
    }

    @ExceptionHandler(FraudDetectionException.class)
    public ProblemDetail handleFraudDetection(FraudDetectionException ex) {
        log.error("Fraud detection failed!", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, EErrorMessage.TRANSACTION_ANALYSIS_FAILED);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error!", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, EErrorMessage.UNEXPECTED_ERROR);
    }

    private static ProblemDetail problem(HttpStatus status, EErrorMessage errorMessage) {
        return ProblemDetail.forStatusAndDetail(status, errorMessage.message());
    }
}
