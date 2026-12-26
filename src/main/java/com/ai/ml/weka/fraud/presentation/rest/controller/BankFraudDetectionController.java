package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.FraudAnalysisService;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;
import com.ai.ml.weka.fraud.presentation.rest.request.AnalysisSearchRequest;
import com.ai.ml.weka.fraud.presentation.rest.request.TransactionRequest;
import com.ai.ml.weka.fraud.presentation.rest.response.FraudAnalysisResponse;
import com.ai.ml.weka.fraud.presentation.rest.response.FraudPredictionResponse;
import com.ai.ml.weka.fraud.presentation.rest.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@Tag(name = "BankFraudDetection", description = "Fraud detection for bank transactions")
@RestController
@RequestMapping(path = "/api/v1/fraud")
public class BankFraudDetectionController {
    private static final Logger log = LoggerFactory.getLogger(BankFraudDetectionController.class);
    private final FraudAnalysisService fraudAnalysisService;

    public BankFraudDetectionController(FraudAnalysisService fraudAnalysisService) {
        this.fraudAnalysisService = fraudAnalysisService;
    }

    @Operation(summary = "Classify a transaction")
    @ApiResponse(responseCode = "200", description = "Transaction analyzed")
    @ApiResponse(responseCode = "400", description = "Invalid request data",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class)))
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(
                    mediaType = "application/json",
                    examples = {
                            @ExampleObject(name = "International",
                                    value = """
                                            {"amount": 5000.00, "origin": "INTERNATIONAL"}
                                            """),
                            @ExampleObject(name = "Domestic",
                                    value = """
                                            {"amount": 200.00, "origin": "DOMESTIC"}
                                            """)
                    }))
    @PostMapping(path = "/predictions")
    public FraudPredictionResponse predictFraud(
            @Valid @RequestBody TransactionRequest request
    ) {
        log.info("Starting inference...");
        Transaction transaction = request.toTransaction();
        FraudVerdict fraudVerdict = this.fraudAnalysisService.analyze(transaction);
        log.debug("Prediction response ready: fraud={}", fraudVerdict.isFraud());
        return FraudPredictionResponse.from(transaction, fraudVerdict);
    }

    @Operation(summary = "Search the stored analyses")
    @ApiResponse(responseCode = "200", description = "Page of analyses")
    @ApiResponse(responseCode = "400", description = "Invalid search parameters",
        content = @Content(mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping(path = "/analyses")
    public PagedResponse<FraudAnalysisResponse> findAnalyses(
        @Valid @ParameterObject AnalysisSearchRequest request
    ) {
        return PagedResponse.fromDomain(
            this.fraudAnalysisService.findAnalyses(request.toFilter(), request.toPageQuery()),
            FraudAnalysisResponse::fromDomain);
    }

    @Operation(summary = "Find an analysis by id")
    @ApiResponse(responseCode = "200", description = "Analysis found")
    @ApiResponse(responseCode = "404", description = "Analysis not found",
        content = @Content(mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping(path = "/analyses/{id}")
    public FraudAnalysisResponse findAnalysisById(@PathVariable long id) {
        return FraudAnalysisResponse.fromDomain(this.fraudAnalysisService.findAnalysisById(id));
    }
}
