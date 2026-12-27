package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.FraudReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "FraudReport", description = "Report of the model metrics and the analysis history")
@RestController
@RequestMapping("/api/v1/fraud")
public class FraudReportController {

    private static final String ATTACHMENT = ContentDisposition.attachment()
        .filename("fraud-report.pdf")
        .build()
        .toString();

    private final FraudReportService fraudReportService;

    public FraudReportController(FraudReportService fraudReportService) {
        this.fraudReportService = fraudReportService;
    }

    @Operation(summary = "Download the fraud report as a PDF")
    @ApiResponse(responseCode = "200", description = "Report generated",
        content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
            schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "No model evaluation saved yet",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Database unavailable",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
            schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping(value = "/report", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download() {
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, ATTACHMENT)
            .body(this.fraudReportService.generateReport());
    }
}
