package com.ai.ml.weka.fraud.infrastructure.report;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.report.FraudReport;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

public class OpenPdfReportGeneratorTest {
    private static final Instant GENERATED_AT = Instant.parse("2026-12-26T12:00:00Z");
    private static final Instant EVALUATED_AT = Instant.parse("2026-12-25T08:30:00Z");
    private static final Instant ANALYZED_AT = Instant.parse("2026-12-24T23:15:00Z");

    private static final ModelEvaluation EVALUATION =
        new ModelEvaluation(40, 10, 0.95, 0.6, 0.9, 0.85, 0.874, 0.88, 0.45, 17, 2, 21, 3);
    private static final ModelEvaluation EVALUATION_WITHOUT_RATIOS =
        new ModelEvaluation(2, 2, null, null, null, null, null, null, null, 0, 0, 1, 1);

    private static final FraudAnalysis FRAUD = new FraudAnalysis(
        1L, new Transaction(15000.5, EOrigin.INTERNATIONAL), true, ANALYZED_AT,
        0.9123, List.of(EFraudReason.MODEL));
    private static final FraudAnalysis LEGITIMATE = new FraudAnalysis(
        2L, new Transaction(20, EOrigin.DOMESTIC), false, ANALYZED_AT);

    private final OpenPdfReportGenerator pdfReportGenerator = new OpenPdfReportGenerator();

    @ParameterizedTest
    @ValueSource(strings = {
        "Fraud Detection Report",
        "Generated at: 2026-12-26 12:00:00 UTC",
        "Model evaluation",
        "Evaluated at 2026-12-25 08:30:00 UTC",
        "Total examples 40",
        "Folds 10",
        "Accuracy 95.00%",
        "Baseline accuracy (ZeroR) 60.00%",
        "Precision 90.00%",
        "Recall 85.00%",
        "F1 score 87.40%",
        "PR-AUC 88.00%",
        "Baseline PR-AUC (ZeroR) 45.00%",
        "True positives 17",
        "False positives 2",
        "True negatives 21",
        "False negatives 3",
        "Total analyses 7",
        "Total frauds 4",
        "Recent analyses",
        "2026-12-24 23:15:00 UTC 15000.50 INTERNATIONAL Yes 91.23% MODEL",
        "2026-12-24 23:15:00 UTC 20.00 DOMESTIC No n/a n/a"
    })
    void rendersTheReportContent(String expected) throws IOException {
        byte[] pdf = this.pdfReportGenerator.generateReport(report(EVALUATION, List.of(FRAUD, LEGITIMATE)));

        assertThat(textOf(pdf)).contains(withoutSpaces(expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Accuracy n/a",
        "Baseline accuracy (ZeroR) n/a",
        "Precision n/a",
        "Recall n/a",
        "F1 score n/a",
        "PR-AUC n/a",
        "Baseline PR-AUC (ZeroR) n/a"
    })
    void showsMissingRatiosAsNotAvailable(String expected) throws IOException {
        byte[] pdf = this.pdfReportGenerator.generateReport(report(EVALUATION_WITHOUT_RATIOS, List.of()));

        assertThat(textOf(pdf)).contains(withoutSpaces(expected));
    }

    // Uses the raw text: a name broken across two lines must not be found
    @ParameterizedTest
    @EnumSource(EFraudReason.class)
    void keepsEachReasonNameOnASingleLine(EFraudReason reason) throws IOException {
        FraudAnalysis analysis = new FraudAnalysis(
            3L, new Transaction(20, EOrigin.DOMESTIC), true, ANALYZED_AT, 0.9, List.of(EFraudReason.values()));

        byte[] pdf = this.pdfReportGenerator.generateReport(report(EVALUATION, List.of(analysis)));

        try (PdfReader reader = new PdfReader(pdf)) {
            assertThat(new PdfTextExtractor(reader).getTextFromPage(1)).contains(reason.name());
        }
    }

    @Test
    void repeatsTheTableHeaderOnEveryPage() throws IOException {
        List<FraudAnalysis> analyses = Collections.nCopies(100, FRAUD);

        List<String> pages = pagesOf(this.pdfReportGenerator.generateReport(report(EVALUATION, analyses)));

        assertThat(pages)
            .hasSizeGreaterThan(1)
            .allSatisfy(page -> assertThat(page).contains("Probability"));
    }

    private static FraudReport report(ModelEvaluation evaluation, List<FraudAnalysis> analyses) {
        return new FraudReport(
            GENERATED_AT, new ModelEvaluationSnapshot(EVALUATED_AT, evaluation), 7, 4, analyses);
    }

    private static String textOf(byte[] pdf) throws IOException {
        return String.join("", pagesOf(pdf));
    }

    // The extracted spacing depends on the layout, so texts are compared without it
    private static List<String> pagesOf(byte[] pdf) throws IOException {
        try (PdfReader reader = new PdfReader(pdf)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            return IntStream.rangeClosed(1, reader.getNumberOfPages())
                .mapToObj(page -> withoutSpaces(extract(extractor, page)))
                .toList();
        }
    }

    private static String withoutSpaces(String text) {
        return text.replaceAll("\\s", "");
    }

    private static String extract(PdfTextExtractor extractor, int page) {
        try {
            return extractor.getTextFromPage(page);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
