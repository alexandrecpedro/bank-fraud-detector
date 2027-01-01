package com.ai.ml.weka.fraud.domain.model.user;

import java.util.regex.Pattern;

/**
 * Email address, kept in lower case so that login and uniqueness ignore case.
 */
public record Email(String value) {
    private static final int MAX_LENGTH = 254;
    private static final TextRule RULE = new TextRule(
        Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"), MAX_LENGTH, "Invalid email!");

    public Email {
        value = RULE.apply(value);
    }

    /**
     * Form that is safe to log.
     */
    public String masked() {
        return value.charAt(0) + "***" + value.substring(value.indexOf('@'));
    }

    @Override
    public String toString() {
        return masked();
    }
}
