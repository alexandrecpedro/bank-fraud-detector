package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

    @Schema(defaultValue = "1")
    @Min(value = 1, message = "page must be at least 1")
    Integer page,

    @Schema(defaultValue = "20")
    @Min(value = 1, message = "size must be at least 1")
    @Max(value = PageQuery.MAX_SIZE, message = "size must be at most 100")
    Integer size,

    @Schema(defaultValue = "analyzedAt,desc", example = "amount,asc")
    @Pattern(regexp = "(analyzedAt|amount)(,(asc|desc))?",
        message = "sort must be analyzedAt or amount, optionally followed by ,asc or ,desc")
    String sort
) {
    private static final Map<String, EAnalysisSortField> SORT_FIELDS = Map.of(
        "analyzedAt", EAnalysisSortField.ANALYZED_AT,
        "amount", EAnalysisSortField.AMOUNT);

    public AnalysisSearchRequest {
        page = Objects.requireNonNullElse(page, 1);
        size = Objects.requireNonNullElse(size, 20);
        sort = Objects.requireNonNullElse(sort, "analyzedAt,desc");
    }

    public FraudAnalysisFilter toFilter() {
        return new FraudAnalysisFilter(origin, isFraud, minAmount, maxAmount, from, to);
    }

    public PageQuery toPageQuery() {
        String field = sort.split(",")[0];
        return new PageQuery(page, size, SORT_FIELDS.get(field), !sort.endsWith(",desc"));
    }
}
