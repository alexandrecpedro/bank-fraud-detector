package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record AnalysisSearchRequest(
    EOrigin origin,
    Boolean isFraud,
    Double minAmount,
    Double maxAmount,

    @Schema(example = "2026-01-01T00:00:00Z")
    Instant from,

    @Schema(example = "2026-12-31T23:59:59Z")
    Instant to,

    @Schema(defaultValue = AnalysisSearchRequest.DEFAULT_SORT, example = AnalysisSearchRequest.SORT_EXAMPLE)
    @Pattern(regexp = AnalysisSearchRequest.SORT_REGEXP, message = AnalysisSearchRequest.SORT_MESSAGE)
    String sort
) {
    private static final String BY_ANALYZED_AT = "analyzedAt";
    private static final String BY_AMOUNT = "amount";
    private static final String ASC = "asc";
    private static final String DESC = "desc";
    private static final String SEPARATOR = ",";
    private static final String ASC_SUFFIX = SEPARATOR + ASC;
    private static final String DESC_SUFFIX = SEPARATOR + DESC;

    private static final String DEFAULT_SORT = BY_ANALYZED_AT + DESC_SUFFIX;
    private static final String SORT_EXAMPLE = BY_AMOUNT + ASC_SUFFIX;
    private static final String SORT_REGEXP =
        "(" + BY_ANALYZED_AT + "|" + BY_AMOUNT + ")(" + SEPARATOR + "(" + ASC + "|" + DESC + "))?";
    private static final String SORT_MESSAGE = "sort must be " + BY_ANALYZED_AT + " or " + BY_AMOUNT
        + ", optionally followed by " + ASC_SUFFIX + " or " + DESC_SUFFIX;

    private static final Map<String, EAnalysisSortField> SORT_FIELDS = Map.of(
        BY_ANALYZED_AT, EAnalysisSortField.ANALYZED_AT,
        BY_AMOUNT, EAnalysisSortField.AMOUNT);

    public AnalysisSearchRequest {
        sort = Objects.requireNonNullElse(sort, DEFAULT_SORT);
    }

    public FraudAnalysisFilter toFilter() {
        return new FraudAnalysisFilter(origin, isFraud, minAmount, maxAmount, from, to);
    }

    public PageQuery toPageQuery(PageWindow window) {
        String field = sort.split(SEPARATOR)[0];
        return new PageQuery(window.page(), window.size(), SORT_FIELDS.get(field), !sort.endsWith(DESC_SUFFIX));
    }
}
