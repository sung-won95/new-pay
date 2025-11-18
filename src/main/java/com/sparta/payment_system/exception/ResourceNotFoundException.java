package com.sparta.payment_system.exception;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }

    public ResourceNotFoundException(ErrorCode errorCode, String additionalMessage) {
        super(errorCode, additionalMessage);
    }
}
