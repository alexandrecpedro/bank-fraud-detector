package com.ai.ml.weka.fraud.domain.model.paging;

import java.util.List;

public record PagedResult<T>(List<T> content, int page, int size, long totalElements) {
    public PagedResult {
        content = List.copyOf(content);
    }

    public int totalPages() {
        return (int) Math.ceilDiv(totalElements, size);
    }
}
