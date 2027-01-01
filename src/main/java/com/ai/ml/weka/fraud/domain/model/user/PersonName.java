package com.ai.ml.weka.fraud.domain.model.user;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Name of a person, kept as typed apart from the surrounding spaces.
 */
public record PersonName(String value) {
    private static final int MAX_LENGTH = 120;
    private static final TextRule RULE = new TextRule(
        Pattern.compile(".+", Pattern.DOTALL), MAX_LENGTH, "Invalid name!", UnaryOperator.identity());

    public PersonName {
        value = RULE.apply(value);
    }
}
