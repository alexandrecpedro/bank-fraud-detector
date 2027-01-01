package com.ai.ml.weka.fraud.domain.model.paging;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;

public record PageWindow(int page, int size) {
    public static final int MAX_SIZE = 100;
    /** Keeps the offset, (page - 1) * size, within an int for any allowed size. */
    public static final int MAX_PAGE = Integer.MAX_VALUE / MAX_SIZE;

    public PageWindow {
        requireWithinRange("Page", page, MAX_PAGE);
        requireWithinRange("Size", size, MAX_SIZE);
    }

    private static void requireWithinRange(String field, int value, int max) {
        if (value < 1 || value > max) {
            throw new IllegalArgumentException(EErrorMessage.PAGE_OUT_OF_RANGE.message(field, max));
        }
    }
}
