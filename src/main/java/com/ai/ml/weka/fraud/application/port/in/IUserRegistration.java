package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;
import com.ai.ml.weka.fraud.domain.model.user.RegisteredUser;

import java.util.UUID;

public interface IUserRegistration {

    /**
     * Registers a user on behalf of an authenticated one.
     *
     * @param requesterId the user asking for the registration
     * @param newUser     the data of the user to create
     * @return the created user, without any credential or hash
     * @throws InvalidRequestException if the data is not valid
     */
    RegisteredUser register(UUID requesterId, NewUser newUser);
}
