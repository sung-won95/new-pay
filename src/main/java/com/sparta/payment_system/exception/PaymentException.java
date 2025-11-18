package com.sparta.payment_system.exception;

public class PaymentException extends BusinessException {

    public PaymentException(ErrorCode errorCode) {
        super(errorCode);
    }

    public PaymentException(ErrorCode errorCode, String additionalMessage) {
        super(errorCode, additionalMessage);
    }
}
