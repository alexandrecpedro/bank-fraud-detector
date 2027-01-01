package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;

import java.nio.charset.StandardCharsets;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/** A new password chosen by a user, before it is hashed. */
public record Password(String value) {
    private static final int MIN_LENGTH = 8;
    private static final int MAX_BYTES = 72; // bounds the cost of hashing untrusted input

    private static final TextRule CONTENT = rule(
        EErrorMessage.INVALID_PASSWORD.message(),
        text -> !text.isBlank() && text.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES);
    private static final TextRule LENGTH = rule(
        EErrorMessage.SHORT_PASSWORD.message(MIN_LENGTH),
        text -> text.length() >= MIN_LENGTH);

    public Password {
        value = LENGTH.apply(CONTENT.apply(value));
    }

    @Override
    public String toString() {
        return "Password[***]";
    }

    private static TextRule rule(String errorMessage, Predicate<String> constraint) {
        return new TextRule(Pattern.compile(".*", Pattern.DOTALL), MAX_BYTES,
            errorMessage, UnaryOperator.identity(), constraint);
    }
}
