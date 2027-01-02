package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IFraudAnalysisQuery;
import com.ai.ml.weka.fraud.application.port.in.IFraudAnalyzer;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelNotReadyException;
import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.CannotCreateTransactionException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class BankFraudDetectionControllerTest {
    private static final String ANALYSES = ApiPaths.ANALYSES;
    private static final String PREDICTIONS = ApiPaths.PREDICTIONS;
    private static final String PAYLOAD = """
            {"amount": 5000, "origin": "INTERNATIONAL"}
            """;
    private static final double PROBABILITY = 0.92;
    private static final FraudAnalysis ANALYSIS = new FraudAnalysis(
        1L, new Transaction(5000, EOrigin.INTERNATIONAL), true, Instant.parse("2026-01-01T10:00:00Z"),
        PROBABILITY, List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT));

    private final IFraudAnalyzer fraudAnalyzer = mock(IFraudAnalyzer.class);
    private final IFraudAnalysisQuery fraudAnalysisQuery = mock(IFraudAnalysisQuery.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new BankFraudDetectionController(fraudAnalyzer, fraudAnalysisQuery))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @ParameterizedTest
    @MethodSource("verdicts")
    void returnsPrediction(List<EFraudReason> reasons, boolean isFraud) throws Exception {
        when(fraudAnalyzer.analyze(any())).thenReturn(new FraudVerdict(reasons, PROBABILITY));

        mockMvc.perform(post(PREDICTIONS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(PAYLOAD))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.isFraud").value(isFraud))
            .andExpect(jsonPath("$.reasons", equalTo(reasons.stream().map(Enum::name).toList())))
            .andExpect(jsonPath("$.fraudProbability").value(PROBABILITY));
    }

    private static Stream<Arguments> verdicts() {
        return Stream.of(
            Arguments.of(List.of(), false),
            Arguments.of(List.of(EFraudReason.MODEL), true),
            Arguments.of(List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT), true));
    }

    @Test
    void returnsAPageOfAnalyses() throws Exception {
        when(fraudAnalysisQuery.findAnalyses(any(), any()))
            .thenReturn(new PagedResult<>(List.of(ANALYSIS), 1, 20, 1));

        mockMvc.perform(get(ANALYSES))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(1))
            .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void returnsAnAnalysisById() throws Exception {
        when(fraudAnalysisQuery.findAnalysisById(1L)).thenReturn(ANALYSIS);

        mockMvc.perform(get(ANALYSES + "/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(5000.0))
            .andExpect(jsonPath("$.fraudProbability").value(PROBABILITY))
            .andExpect(jsonPath("$.reasons",
                equalTo(ANALYSIS.reasons().stream().map(Enum::name).toList())));
    }

    @Test
    void rejectsNegativeAmount() throws Exception {
        mockMvc.perform(post(PREDICTIONS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {"amount": -1, "origin": "DOMESTIC"}
                                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.INVALID_REQUEST.message()))
            .andExpect(jsonPath("$.errorMessages").isNotEmpty());
    }

    @ParameterizedTest
    @MethodSource("invalidSearchParameters")
    void rejectsInvalidSearchParameters(String parameter, String message) throws Exception {
        mockMvc.perform(get(ANALYSES + "?" + parameter))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorMessages[0]").value(message));
    }

    private static Stream<Arguments> invalidSearchParameters() {
        return Stream.of(
            Arguments.of("size=101", "size: size must be at most 100"),
            Arguments.of("page=0", "page: page must be at least 1"),
            Arguments.of("origin=MARS", "origin: " + EErrorMessage.INVALID_VALUE.message()));
    }

    @Test
    void rejectsAnInvertedAmountRange() throws Exception {
        mockMvc.perform(get(ANALYSES + "?minAmount=10&maxAmount=1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.INVALID_AMOUNT_RANGE.message()));
    }

    @Test
    void reportsAnUnknownAnalysisAsNotFound() throws Exception {
        when(fraudAnalysisQuery.findAnalysisById(99L)).thenThrow(new AnalysisNotFoundException(99));

        mockMvc.perform(get(ANALYSES + "/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.ANALYSIS_NOT_FOUND.message(99L)));
    }

    @ParameterizedTest
    @MethodSource("predictionFailures")
    void reportsPredictionFailures(RuntimeException failure, HttpStatus expected, String detail) throws Exception {
        when(fraudAnalyzer.analyze(any())).thenThrow(failure);

        mockMvc.perform(post(PREDICTIONS).contentType(MediaType.APPLICATION_JSON).content(PAYLOAD))
            .andExpect(status().is(expected.value()))
            .andExpect(jsonPath("$.detail").value(detail));
    }

    private static Stream<Arguments> predictionFailures() {
        return Stream.of(
            Arguments.of(new ModelNotReadyException("Not trained!"),
                HttpStatus.SERVICE_UNAVAILABLE, EErrorMessage.SERVICE_NOT_READY.message()),
            Arguments.of(new FraudDetectionException("Weka failed!", new Exception()),
                HttpStatus.INTERNAL_SERVER_ERROR, EErrorMessage.TRANSACTION_ANALYSIS_FAILED.message()),
            Arguments.of(new IllegalStateException("Internal detail"),
                HttpStatus.INTERNAL_SERVER_ERROR, EErrorMessage.UNEXPECTED_ERROR.message()),
            Arguments.of(new IllegalArgumentException("Internal detail"),
                HttpStatus.INTERNAL_SERVER_ERROR, EErrorMessage.UNEXPECTED_ERROR.message()));
    }

    @ParameterizedTest
    @MethodSource("databaseFailures")
    void reportsServiceUnavailableWhenTheDatabaseIsDown(RuntimeException failure) throws Exception {
        when(fraudAnalysisQuery.findAnalyses(any(), any())).thenThrow(failure);

        mockMvc.perform(get(ANALYSES))
            .andExpect(status().isServiceUnavailable());
    }

    private static Stream<RuntimeException> databaseFailures() {
        return Stream.of(
            new DataAccessResourceFailureException("Database is down!"),
            new CannotCreateTransactionException("Database is down!"),
            jpaFailure("57P01"),
            jpaFailure("08006"));
    }

    @Test
    void reportsOtherJpaFailuresAsInternalError() throws Exception {
        when(fraudAnalysisQuery.findAnalyses(any(), any())).thenThrow(jpaFailure("42P01"));

        mockMvc.perform(get(ANALYSES))
            .andExpect(status().isInternalServerError());
    }

    private static JpaSystemException jpaFailure(String sqlState) {
        return new JpaSystemException(
            new RuntimeException(new SQLException("Database failure!", sqlState)));
    }
}
