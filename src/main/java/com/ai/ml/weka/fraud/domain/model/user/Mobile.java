package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Brazilian mobile number, kept as its 11 digits: area code and number, without the country code.
 */
public record Mobile(String value) {
    private static final int LENGTH = 11;
    private static final Pattern PUNCTUATION = Pattern.compile("[\\s().\\-]");
    private static final Pattern COUNTRY_CODE = Pattern.compile("^\\+55");
    private static final Pattern FORMAT = Pattern.compile("[1-9]{2}9\\d{8}");
    private static final UnaryOperator<String> TO_NATIONAL_DIGITS = text ->
        COUNTRY_CODE.matcher(PUNCTUATION.matcher(text.strip()).replaceAll("")).replaceFirst("");
    private static final TextRule RULE = new TextRule(
        FORMAT, LENGTH, EErrorMessage.INVALID_MOBILE.message(), TO_NATIONAL_DIGITS);

    public Mobile {
        value = RULE.apply(value);
    }

    /**
     * Form that is safe to log and to return in responses.
     */
    public String masked() {
        return "(**) *****-" + value.substring(LENGTH - 4);
    }

    @Override
    public String toString() {
        return masked();
    }
}
