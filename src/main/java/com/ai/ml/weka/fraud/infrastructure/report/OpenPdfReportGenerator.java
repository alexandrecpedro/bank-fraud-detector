package com.ai.ml.weka.fraud.infrastructure.report;

import com.ai.ml.weka.fraud.application.port.out.IReportGenerator;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.report.FraudReport;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
public class OpenPdfReportGenerator implements IReportGenerator {
    private static final String TITLE = "Fraud Detection Report";
    private static final String GENERATED_AT = "Generated at: ";
    private static final String NOT_AVAILABLE = "n/a";
    private static final Map<Boolean, String> YES_NO = Map.of(true, "Yes", false, "No");

    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 18, Font.BOLD);
    private static final Font SECTION_FONT = new Font(Font.HELVETICA, 13, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 9, Font.BOLD);
    private static final Font TEXT_FONT = new Font(Font.HELVETICA, 9);
    private static final float SPACING = 8;

    // Dictionaries of label -> value extractor; the declaration order is the order in the PDF
    private static final Map<String, Function<ModelEvaluationSnapshot, String>> EVALUATION_FIELDS = ordered(
        Map.entry("Evaluated at", snapshot -> format(snapshot.evaluatedAt())),
        Map.entry("Total examples", count(ModelEvaluation::totalExamples)),
        Map.entry("Folds", count(ModelEvaluation::folds)),
        Map.entry("Accuracy", ratio(ModelEvaluation::accuracy)),
        Map.entry("Baseline accuracy (ZeroR)", ratio(ModelEvaluation::baselineAccuracy)),
        Map.entry("Precision", ratio(ModelEvaluation::precision)),
        Map.entry("Recall", ratio(ModelEvaluation::recall)),
        Map.entry("F1 score", ratio(ModelEvaluation::f1Score)),
        Map.entry("PR-AUC", ratio(ModelEvaluation::prAuc)),
        Map.entry("Baseline PR-AUC (ZeroR)", ratio(ModelEvaluation::baselinePrAuc)),
        Map.entry("True positives", count(ModelEvaluation::truePositives)),
        Map.entry("False positives", count(ModelEvaluation::falsePositives)),
        Map.entry("True negatives", count(ModelEvaluation::trueNegatives)),
        Map.entry("False negatives", count(ModelEvaluation::falseNegatives)));

    private static final Map<String, Function<FraudReport, String>> TOTAL_FIELDS = ordered(
        Map.entry("Total analyses", report -> String.valueOf(report.totalAnalyses())),
        Map.entry("Total frauds", report -> String.valueOf(report.totalFrauds())));

    private static final Map<String, Column> ANALYSIS_COLUMNS = ordered(
        Map.entry("Analyzed at", new Column(23, analysis -> format(analysis.analyzedAt()))),
        Map.entry("Amount", new Column(11,
            analysis -> String.format(Locale.US, "%.2f", analysis.transaction().amount()))),
        Map.entry("Origin", new Column(16, analysis -> analysis.transaction().origin().name())),
        Map.entry("Fraud", new Column(7, analysis -> YES_NO.get(analysis.isFraud()))),
        Map.entry("Probability", new Column(12, analysis -> percentage(analysis.fraudProbability()))),
        Map.entry("Reasons", new Column(31, OpenPdfReportGenerator::reasons)));

    private static final Map<String, Function<FraudReport, PdfPTable>> SECTIONS = ordered(
        Map.entry("Model evaluation", report -> summary(EVALUATION_FIELDS, report.modelEvaluationSnapshot())),
        Map.entry("Analyses", report -> summary(TOTAL_FIELDS, report)),
        Map.entry("Recent analyses", report -> analysesTable(report.recentAnalyses())));

    @Override
    public byte[] generateReport(FraudReport fraudReport) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, output);
            document.addTitle(TITLE);
            document.open();
            document.add(new Paragraph(TITLE, TITLE_FONT));
            document.add(new Paragraph(GENERATED_AT + format(fraudReport.generatedAt()), TEXT_FONT));
            SECTIONS.forEach((name, content) -> {
                document.add(heading(name));
                document.add(content.apply(fraudReport));
            });
            document.close();
        } catch (DocumentException ex) {
            throw new FraudDetectionException(EErrorMessage.REPORT_GENERATION_FAILED.message(), ex);
        }
        return output.toByteArray();
    }

    private static Paragraph heading(String name) {
        Paragraph paragraph = new Paragraph(name, SECTION_FONT);
        paragraph.setSpacingBefore(SPACING);
        paragraph.setSpacingAfter(SPACING);
        return paragraph;
    }

    // Two columns: label and value
    private static <T> PdfPTable summary(Map<String, Function<T, String>> fields, T source) {
        PdfPTable table = fullWidthTable(2);
        fields.forEach((label, value) -> {
            table.addCell(new Phrase(label, HEADER_FONT));
            table.addCell(new Phrase(value.apply(source), TEXT_FONT));
        });
        return table;
    }

    // One column per entry and one row per item; the header repeats on each page
    private static PdfPTable analysesTable(List<FraudAnalysis> analyses) {
        PdfPTable table = fullWidthTable(ANALYSIS_COLUMNS.size());
        table.setWidths(relativeWidths(ANALYSIS_COLUMNS.values()));
        table.setHeaderRows(1);
        ANALYSIS_COLUMNS.keySet().forEach(label -> table.addCell(new Phrase(label, HEADER_FONT)));
        analyses.forEach(analysis -> ANALYSIS_COLUMNS.values()
            .forEach(column -> table.addCell(new Phrase(column.value().apply(analysis), TEXT_FONT))));
        return table;
    }

    private static float[] relativeWidths(Collection<Column> columns) {
        float[] widths = new float[columns.size()];
        Iterator<Column> iterator = columns.iterator();
        IntStream.range(0, widths.length).forEach(i -> widths[i] = iterator.next().width());
        return widths;
    }

    private static PdfPTable fullWidthTable(int columns) {
        PdfPTable table = new PdfPTable(columns);
        table.setWidthPercentage(100);
        return table;
    }

    // Map.of does not keep the order of the entries, so a LinkedHashMap is used
    @SafeVarargs
    private static <V> Map<String, V> ordered(Map.Entry<String, V>... entries) {
        return Arrays.stream(entries).collect(Collectors.collectingAndThen(
            Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (_, second) -> second, LinkedHashMap::new),
            Collections::unmodifiableMap));
    }

    private static Function<ModelEvaluationSnapshot, String> count(ToIntFunction<ModelEvaluation> metric) {
        return snapshot -> String.valueOf(metric.applyAsInt(snapshot.modelEvaluation()));
    }

    private static Function<ModelEvaluationSnapshot, String> ratio(Function<ModelEvaluation, Double> metric) {
        return snapshot -> percentage(metric.apply(snapshot.modelEvaluation()));
    }

    private static String format(Instant instant) {
        return DATE_FORMAT.format(instant);
    }

    // Ratios from 0 to 1; null when the value could not be calculated or was not stored
    private static String percentage(Double ratio) {
        return Optional.ofNullable(ratio)
            .map(value -> String.format(Locale.US, "%.2f%%", value * 100))
            .orElse(NOT_AVAILABLE);
    }

    private static String reasons(FraudAnalysis analysis) {
        return Optional.of(analysis.reasons())
            .filter(Predicate.not(List::isEmpty))
            .map(list -> list.stream().map(Enum::name).collect(Collectors.joining(", ")))
            .orElse(NOT_AVAILABLE);
    }

    // Width is relative to the other columns
    private record Column(float width, Function<FraudAnalysis, String> value) {
    }
}
