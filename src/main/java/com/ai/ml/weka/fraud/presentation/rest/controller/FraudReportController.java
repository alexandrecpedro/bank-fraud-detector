package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IFraudReportQuery;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.documentation.SecuritySchemes;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "FraudReport", description = "Report of the model metrics and the analysis history")
@SecurityRequirement(name = SecuritySchemes.BEARER)
@RestController
@RequestMapping(ApiPaths.REPORT)
public class FraudReportController {
    private static final String ATTACHMENT = ContentDisposition.attachment()
        .filename("fraud-report.pdf")
        .build()
        .toString();

    private final IFraudReportQuery fraudReportQuery;

    public FraudReportController(IFraudReportQuery fraudReportQuery) {
        this.fraudReportQuery = fraudReportQuery;
    }

    @Operation(summary = "Download the fraud report as a PDF", description = SecuritySchemes.REQUIRES_ADMIN)
    @ApiResponse(responseCode = "200", description = "Report generated",
        content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
            schema = @Schema(type = "string", format = "binary")))
    @ProblemResponses.NotFound
    @ProblemResponses.Unavailable
    @ProblemResponses.Unauthorized
    @ProblemResponses.Forbidden
    @GetMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download() {
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, ATTACHMENT)
            .body(this.fraudReportQuery.generateReport());
    }
}
