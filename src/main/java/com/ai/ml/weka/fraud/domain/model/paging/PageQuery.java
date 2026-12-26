package com.ai.ml.weka.fraud.domain.model.paging;

import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;

import java.util.Objects;

public record PageQuery(
    int page,
    int size,
    EAnalysisSortField analysisSortField,
    boolean ascending) {
    public static final int MAX_SIZE = 100;

    public PageQuery {
        if (page < 1) {
            throw new IllegalArgumentException("Page cannot be zero / negative!");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE + "!");
        }
        Objects.requireNonNull(analysisSortField, "Sort field is required!");
    }
}
