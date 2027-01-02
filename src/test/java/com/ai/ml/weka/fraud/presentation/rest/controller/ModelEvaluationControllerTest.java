package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IModelEvaluationQuery;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ModelEvaluationControllerTest {
    private static final String LATEST_PATH = ApiPaths.LATEST_EVALUATION;
    private static final String HISTORY_PATH = ApiPaths.EVALUATIONS;
    private static final String BY_ID_PATH = HISTORY_PATH + "/{id}";

    private static final String PAGE_PARAM = "page";
    private static final String SIZE_PARAM = "size";
    private static final String DETAIL = "$.detail";

    private static final long ID = 7L;
    private static final String EVALUATED_AT = "2026-01-15T10:30:00Z";
    private static final ModelEvaluationSnapshot SNAPSHOT = new ModelEvaluationSnapshot(
        ID,
        Instant.parse(EVALUATED_AT),
        new ModelEvaluation(20, 10, 0.9, 0.5, 0.8, 0.7, 0.75, 0.85, 0.4, 7, 2, 8, 3)
    );

    private final IModelEvaluationQuery modelEvaluationQuery = mock(IModelEvaluationQuery.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new ModelEvaluationController(this.modelEvaluationQuery))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @Test
    void returnsTheLatestSavedEvaluation() throws Exception {
        when(this.modelEvaluationQuery.findLatest()).thenReturn(SNAPSHOT);

        this.mockMvc.perform(get(LATEST_PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(ID))
            .andExpect(jsonPath("$.evaluatedAt").value(EVALUATED_AT))
            .andExpect(jsonPath("$.modelEvaluation.totalExamples").value(20))
            .andExpect(jsonPath("$.modelEvaluation.accuracy").value(0.9))
            .andExpect(jsonPath("$.modelEvaluation.baselineAccuracy").value(0.5))
            .andExpect(jsonPath("$.modelEvaluation.prAuc").value(0.85))
            .andExpect(jsonPath("$.modelEvaluation.baselinePrAuc").value(0.4));
    }

    @Test
    void reportsNotFoundWhenNoEvaluationWasSaved() throws Exception {
        when(this.modelEvaluationQuery.findLatest()).thenThrow(new ModelEvaluationNotFoundException());

        this.mockMvc.perform(get(LATEST_PATH))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath(DETAIL).value(EErrorMessage.NO_MODEL_EVALUATION.message()));
    }

    @Test
    void returnsTheRequestedPageOfEvaluations() throws Exception {
        when(this.modelEvaluationQuery.findAll(new PageWindow(2, 5)))
            .thenReturn(new PagedResult<>(List.of(SNAPSHOT), 2, 5, 6));

        this.mockMvc.perform(get(HISTORY_PATH).param(PAGE_PARAM, "2").param(SIZE_PARAM, "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(ID))
            .andExpect(jsonPath("$.content[0].evaluatedAt").value(EVALUATED_AT))
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.size").value(5))
            .andExpect(jsonPath("$.totalElements").value(6))
            .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void usesTheFirstPageOfTwentyByDefault() throws Exception {
        when(this.modelEvaluationQuery.findAll(new PageWindow(1, 20)))
            .thenReturn(new PagedResult<>(List.of(), 1, 20, 0));

        this.mockMvc.perform(get(HISTORY_PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty())
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(20));
    }

    @ParameterizedTest(name = "{0}={1}")
    @CsvSource({
        PAGE_PARAM + ", 0",
        PAGE_PARAM + ", abc",
        SIZE_PARAM + ", 0",
        SIZE_PARAM + ", 101"
    })
    void rejectsAnInvalidPageWindow(String parameter, String value) throws Exception {
        this.mockMvc.perform(get(HISTORY_PATH).param(parameter, value))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(DETAIL).value(EErrorMessage.INVALID_REQUEST.message()));

        verifyNoInteractions(this.modelEvaluationQuery);
    }

    @Test
    void returnsTheEvaluationWithTheGivenId() throws Exception {
        when(this.modelEvaluationQuery.findById(ID)).thenReturn(SNAPSHOT);

        this.mockMvc.perform(get(BY_ID_PATH, ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(ID))
            .andExpect(jsonPath("$.modelEvaluation.accuracy").value(0.9));
    }

    @Test
    void reportsNotFoundForAnUnknownId() throws Exception {
        when(this.modelEvaluationQuery.findById(ID)).thenThrow(new ModelEvaluationNotFoundException(ID));

        this.mockMvc.perform(get(BY_ID_PATH, ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath(DETAIL).value(EErrorMessage.MODEL_EVALUATION_NOT_FOUND.message(ID)));
    }

    @Test
    void rejectsANonNumericId() throws Exception {
        this.mockMvc.perform(get(BY_ID_PATH, "abc"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(this.modelEvaluationQuery);
    }
}
