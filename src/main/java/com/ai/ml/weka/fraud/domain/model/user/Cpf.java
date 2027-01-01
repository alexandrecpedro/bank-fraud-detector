package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Brazilian individual taxpayer number, kept as its 11 digits.
 */
public record Cpf(String value) {
    private static final int LENGTH = 11;
    private static final int FIRST_CHECK_DIGIT = 9;
    private static final int SECOND_CHECK_DIGIT = 10;
    private static final Pattern PUNCTUATION = Pattern.compile("[.\\-]");
    /** Eleven digits that are not all the same one. */
    private static final Pattern FORMAT = Pattern.compile("(?!(\\d)\\1{10})\\d{11}");
    private static final UnaryOperator<String> REMOVE_PUNCTUATION =
        text -> PUNCTUATION.matcher(text.strip()).replaceAll("");
    private static final TextRule RULE = new TextRule(
        FORMAT, LENGTH, EErrorMessage.INVALID_CPF.message(),
        REMOVE_PUNCTUATION, Cpf::hasValidCheckDigits);

    public Cpf {
        value = RULE.apply(value);
    }

    /**
     * Form that is safe to log and to return in responses.
     */
    public String masked() {
        return "***.%s.%s-**".formatted(value.substring(3, 6), value.substring(6, 9));
    }

    @Override
    public String toString() {
        return masked();
    }

    private static boolean hasValidCheckDigits(String digits) {
        return hasCheckDigit(digits, FIRST_CHECK_DIGIT)
            && hasCheckDigit(digits, SECOND_CHECK_DIGIT);
    }

    private static boolean hasCheckDigit(String digits, int position) {
        int sum = IntStream.range(0, position)
            .map(i -> digitAt(digits, i) * (position + 1 - i))
            .sum();
        return sum * 10 % 11 % 10 == digitAt(digits, position);
    }

    private static int digitAt(String digits, int index) {
        return Character.digit(digits.charAt(index), 10);
    }
}
