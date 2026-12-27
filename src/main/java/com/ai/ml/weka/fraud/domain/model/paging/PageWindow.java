package com.ai.ml.weka.fraud.domain.model.paging;

public record PageWindow(int page, int size) {
    public static final int MAX_SIZE = 100;

    public PageWindow {
        if (page < 1) {
            throw new IllegalArgumentException("Page cannot be zero / negative!");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE + "!");
        }
    }
}
