package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Objects;

public record PageWindowRequest(
    @Schema(defaultValue = "1")
    @Min(value = 1, message = "page must be at least 1")
    @Max(value = PageWindow.MAX_PAGE, message = "page must be at most " + PageWindow.MAX_PAGE)
    Integer page,

    @Schema(defaultValue = "20")
    @Min(value = 1, message = "size must be at least 1")
    @Max(value = PageWindow.MAX_SIZE, message = "size must be at most " + PageWindow.MAX_SIZE)
    Integer size
) {
    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;

    public PageWindowRequest {
        page = Objects.requireNonNullElse(page, DEFAULT_PAGE);
        size = Objects.requireNonNullElse(size, DEFAULT_SIZE);
    }

    public PageWindow toPageWindow() {
        return new PageWindow(page, size);
    }
}
