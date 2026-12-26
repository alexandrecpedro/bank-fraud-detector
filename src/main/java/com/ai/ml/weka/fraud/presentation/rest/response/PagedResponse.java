package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.function.Function;

@Schema(description = "Page of results")
public record PagedResponse<T>(
    @Schema(description = "Items of the current page")
    List<T> content,

    @Schema(description = "Current page, starting at 1", example = "1")
    int page,

    @Schema(description = "Maximum items per page", example = "20")
    int size,

    @Schema(description = "Total items matching the filters", example = "42")
    long totalElements,

    @Schema(description = "Total pages", example = "3")
    int totalPages
) {
    public static <D, R> PagedResponse<R> fromDomain(PagedResult<D> result, Function<D, R> mapper) {
        return new PagedResponse<>(
            result.content().stream().map(mapper).toList(),
            result.page(),
            result.size(),
            result.totalElements(),
            result.totalPages()
        );
    }
}
