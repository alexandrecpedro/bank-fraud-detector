package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Brazilian individual taxpayer number, kept as its 11 digits.
 */
public record Cpf(String value) {

    private static final Pattern PUNCTUATION = Pattern.compile("[.\\-]");
    private static final Pattern ELEVEN_DIGITS = Pattern.compile("\\d{11}");
    private static final Pattern SINGLE_REPEATED_DIGIT = Pattern.compile("(\\d)\\1{10}");
    private static final int FIRST_CHECK_DIGIT = 9;
    private static final int SECOND_CHECK_DIGIT = 10;

    public Cpf {
        value = value == null ? "" : PUNCTUATION.matcher(value.strip()).replaceAll("");
        if (!isValid(value)) {
            throw new InvalidRequestException("Invalid CPF");
        }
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

    private static boolean isValid(String digits) {
        return ELEVEN_DIGITS.matcher(digits).matches()
            && !SINGLE_REPEATED_DIGIT.matcher(digits).matches()
            && hasCheckDigit(digits, FIRST_CHECK_DIGIT)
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
