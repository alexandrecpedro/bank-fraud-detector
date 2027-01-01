package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalization and validation shared by text values that ignore case.
 */
record TextRule(Pattern format, int maxLength, String errorMessage) {

    String apply(String raw) {
        String value = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
        if (value.length() > maxLength || !format.matcher(value).matches()) {
            throw new InvalidRequestException(errorMessage);
        }
        return value;
    }
}
