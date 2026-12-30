package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.user.Cpf;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.Password;

import java.time.Instant;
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

    record NewUser(String name, Email email, Cpf cpf, Password password, ERole role) {

        public NewUser {
            if (email == null || cpf == null || password == null || role == null) {
                throw new InvalidRequestException("Email, CPF, password and role are required!");
            }
        }
    }

    record RegisteredUser(UUID id, String name, ERole role, boolean active, Instant createdAt) {
    }
}
