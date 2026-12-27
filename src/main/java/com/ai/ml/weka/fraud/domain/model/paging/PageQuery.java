package com.ai.ml.weka.fraud.domain.model.paging;

import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;

import java.util.Objects;

public record PageQuery(
    int page,
    int size,
    EAnalysisSortField analysisSortField,
    boolean ascending) {
    public static final int MAX_SIZE = PageWindow.MAX_SIZE;

    public PageQuery {
        new PageWindow(page, size); // same page and size invariants
        Objects.requireNonNull(analysisSortField, "Sort field is required!");
    }
}
