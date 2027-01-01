package com.ai.ml.weka.fraud.domain.exception;

public class RoleNotAllowedException extends RuntimeException {
    public RoleNotAllowedException() {
        super(EErrorMessage.OPERATION_NOT_ALLOWED.message());
    }
}
