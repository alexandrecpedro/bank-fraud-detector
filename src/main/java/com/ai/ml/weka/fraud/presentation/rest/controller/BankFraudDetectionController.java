package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IFraudAnalysisQuery;
import com.ai.ml.weka.fraud.application.port.in.IFraudAnalyzer;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.documentation.SecuritySchemes;
import com.ai.ml.weka.fraud.presentation.rest.request.AnalysisSearchRequest;
import com.ai.ml.weka.fraud.presentation.rest.request.PageWindowRequest;
import com.ai.ml.weka.fraud.presentation.rest.request.TransactionRequest;
import com.ai.ml.weka.fraud.presentation.rest.response.FraudAnalysisResponse;
import com.ai.ml.weka.fraud.presentation.rest.response.FraudPredictionResponse;
import com.ai.ml.weka.fraud.presentation.rest.response.PagedResponse;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@Tag(name = "BankFraudDetection", description = "Fraud detection for bank transactions")
@SecurityRequirement(name = SecuritySchemes.BEARER)
@RestController
public class BankFraudDetectionController {
    private static final Logger log = LoggerFactory.getLogger(BankFraudDetectionController.class);

    private final IFraudAnalyzer fraudAnalyzer;
    private final IFraudAnalysisQuery fraudAnalysisQuery;

    public BankFraudDetectionController(IFraudAnalyzer fraudAnalyzer, IFraudAnalysisQuery fraudAnalysisQuery) {
        this.fraudAnalyzer = fraudAnalyzer;
        this.fraudAnalysisQuery = fraudAnalysisQuery;
    }

    @Operation(summary = "Classify a transaction", description = SecuritySchemes.REQUIRES_CLIENT_OR_ADMIN)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE,
            examples = {
                @ExampleObject(name = "International", value = """
                    {"amount": 5000.00, "origin": "INTERNATIONAL"}
                    """),
                @ExampleObject(name = "Domestic", value = """
                    {"amount": 200.00, "origin": "DOMESTIC"}
                    """)
            }))
    @ApiResponse(responseCode = "200", description = "Transaction analyzed", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.InternalError
    @ProblemResponses.Unavailable
    @ProblemResponses.Unauthorized
    @ProblemResponses.Forbidden
    @PostMapping(path = ApiPaths.PREDICTIONS)
    public FraudPredictionResponse predictFraud(@Valid @RequestBody TransactionRequest request) {
        log.info("Starting inference...");
        Transaction transaction = request.toTransaction();
        FraudVerdict fraudVerdict = this.fraudAnalyzer.analyze(transaction);
        log.debug("Prediction response ready: fraud={}", fraudVerdict.isFraud());
        return FraudPredictionResponse.from(transaction, fraudVerdict);
    }

    @Operation(summary = "Search the stored analyses", description = SecuritySchemes.REQUIRES_ADMIN)
    @ApiResponse(responseCode = "200", description = "Page of analyses", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.Unavailable
    @ProblemResponses.Unauthorized
    @ProblemResponses.Forbidden
    @GetMapping(path = ApiPaths.ANALYSES)
    public PagedResponse<FraudAnalysisResponse> findAnalyses(
        @Valid @ParameterObject AnalysisSearchRequest search,
        @Valid @ParameterObject PageWindowRequest window
    ) {
        return PagedResponse.fromDomain(
            this.fraudAnalysisQuery.findAnalyses(search.toFilter(), search.toPageQuery(window.toPageWindow())),
            FraudAnalysisResponse::fromDomain);
    }

    @Operation(summary = "Find an analysis by id", description = SecuritySchemes.REQUIRES_ADMIN)
    @ApiResponse(responseCode = "200", description = "Analysis found", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.NotFound
    @ProblemResponses.Unavailable
    @ProblemResponses.Unauthorized
    @ProblemResponses.Forbidden
    @GetMapping(path = ApiPaths.ANALYSES + "/{id}")
    public FraudAnalysisResponse findAnalysisById(@PathVariable long id) {
        return FraudAnalysisResponse.fromDomain(this.fraudAnalysisQuery.findAnalysisById(id));
    }
}
