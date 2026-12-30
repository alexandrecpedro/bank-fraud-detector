package com.ai.ml.weka.fraud.domain.exception;

public class RoleNotAllowedException extends RuntimeException {
    public RoleNotAllowedException() {
        super("You are not allowed to register a user with this role!");
    }
}
