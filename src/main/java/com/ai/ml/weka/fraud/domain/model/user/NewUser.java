package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

/**
 * User to be registered. At least one of email and mobile is required.
 */
public record NewUser(
    PersonName name,
    Username username,
    Email email,
    Mobile mobile,
    Password password,
    ERole role) {

    public NewUser {
        boolean hasContact = email != null || mobile != null;
        if (name == null || username == null || !hasContact || password == null || role == null) {
            throw new InvalidRequestException(EErrorMessage.INVALID_REQUEST.message());
        }
    }
}
