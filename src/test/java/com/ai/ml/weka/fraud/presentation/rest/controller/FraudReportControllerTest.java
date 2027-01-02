package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IFraudReportQuery;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class FraudReportControllerTest {
    private static final String PATH = ApiPaths.REPORT;
    private static final String ATTACHMENT = "attachment; filename=\"fraud-report.pdf\"";

    private final IFraudReportQuery fraudReportQuery = mock(IFraudReportQuery.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new FraudReportController(this.fraudReportQuery))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @Test
    void downloadsTheReportAsAPdfAttachment() throws Exception {
        byte[] report = "%PDF-report".getBytes(StandardCharsets.US_ASCII);
        when(this.fraudReportQuery.generateReport()).thenReturn(report);

        this.mockMvc.perform(get(PATH))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, ATTACHMENT))
            .andExpect(content().bytes(report));
    }

    @ParameterizedTest
    @ValueSource(strings = {MediaType.APPLICATION_PDF_VALUE, MediaType.ALL_VALUE})
    void reportsNotFoundWhenNoEvaluationWasSaved(String accept) throws Exception {
        when(this.fraudReportQuery.generateReport()).thenThrow(new ModelEvaluationNotFoundException());

        this.mockMvc.perform(get(PATH).header(HttpHeaders.ACCEPT, accept))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value(EErrorMessage.NO_MODEL_EVALUATION.message()));
    }
}
