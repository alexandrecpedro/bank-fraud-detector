package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Normalization and validation shared by text values.
 *
 * @param normalizer applied to the stripped text before it is validated
 * @param constraint what the format cannot express, checked only on text that matches it
 */
record TextRule(Pattern format, int maxLength, String errorMessage, UnaryOperator<String> normalizer,
                Predicate<String> constraint) {

    /**
     * Rule fully described by its format.
     */
    TextRule(Pattern format, int maxLength, String errorMessage, UnaryOperator<String> normalizer) {
        this(format, maxLength, errorMessage, normalizer, value -> true);
    }

    /**
     * Rule for values that ignore case.
     */
    TextRule(Pattern format, int maxLength, String errorMessage) {
        this(format, maxLength, errorMessage, text -> text.toLowerCase(Locale.ROOT));
    }

    String apply(String raw) {
        String value = normalizer.apply(raw == null ? "" : raw.strip());
        if (value.length() > maxLength || !format.matcher(value).matches() || !constraint.test(value)) {
            throw new InvalidRequestException(errorMessage);
        }
        return value;
    }
}
