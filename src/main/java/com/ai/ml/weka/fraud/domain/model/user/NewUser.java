package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

public record NewUser(String name, Email email, Cpf cpf, Password password, ERole role) {

    public NewUser {
        if (email == null || cpf == null || password == null || role == null) {
            throw new InvalidRequestException("Email, CPF, password and role are required!");
        }
    }
}
