package com.ai.ml.weka.fraud.presentation.rest.exception;

import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelNotReadyException;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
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
    private static final Logger  log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders httpHeaders,
            HttpStatusCode httpStatusCode, WebRequest webRequest
    ) {
        List<String> errorMessages = ex.getBindingResult().getFieldErrors().stream()
                .map(ApiExceptionHandler::toErrorMessage)
                .toList();
        log.warn("Invalid request: {}!", errorMessages);

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                httpStatusCode, "Invalid request!"
        );
        problemDetail.setProperty("errorMessages", errorMessages);
        return handleExceptionInternal(ex, problemDetail, httpHeaders,
                httpStatusCode, webRequest);
    }

    private static String toErrorMessage(FieldError fieldError) {
        // A binding failure carries Spring's internal conversion message
        String message = fieldError.isBindingFailure() ? "invalid value" : fieldError.getDefaultMessage();
        return fieldError.getField() + ": " + message;
    }

    @ExceptionHandler(AnalysisNotFoundException.class)
    public ProblemDetail handleAnalysisNotFound(AnalysisNotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidArgument(IllegalArgumentException ex) {
        log.warn("Invalid argument: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ModelNotReadyException.class)
    public ProblemDetail handleModelNotReady(ModelNotReadyException ex) {
        log.warn("Service not ready: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, "The service is not ready! Try again later.");
    }

    @ExceptionHandler(TrainingInProgressException.class)
    public ProblemDetail handleTrainingInProgress(TrainingInProgressException ex) {
        log.warn("Training rejected: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ProblemDetail handleDatabaseUnavailable(RuntimeException ex) {
        log.error("Database unavailable!", ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, "The service is temporarily unavailable! Try again later.");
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
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "The transaction could not be analyzed!");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error!", ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error!");
    }
}
