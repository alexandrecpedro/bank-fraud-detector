package com.ai.ml.weka.fraud.domain.model.user;

import java.util.regex.Pattern;

/**
 * Login name, kept in lower case so that login and uniqueness ignore case.
 */
public record Username(String value) {
    private static final int MAX_LENGTH = 30;
    private static final TextRule RULE = new TextRule(
        Pattern.compile("[a-z][a-z0-9._-]{2,29}"), MAX_LENGTH,
        "Username must have 3 to 30 characters: letters, digits, '.', '_' or '-', starting with a letter");

    public Username {
        value = RULE.apply(value);
    }
}
