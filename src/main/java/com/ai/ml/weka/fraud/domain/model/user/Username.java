package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;

import java.util.regex.Pattern;

/**
 * Login name, kept in lower case so that login and uniqueness ignore case.
 */
public record Username(String value) {
    private static final int MAX_LENGTH = 30;
    private static final TextRule RULE = new TextRule(
        Pattern.compile("[a-z][a-z0-9._-]{2,29}"), MAX_LENGTH,
        EErrorMessage.INVALID_USERNAME.message());

    public Username {
        value = RULE.apply(value);
    }
}
