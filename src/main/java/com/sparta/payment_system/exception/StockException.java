package com.sparta.payment_system.exception;

public class StockException extends BusinessException {

    public StockException(ErrorCode errorCode) {
        super(errorCode);
    }

    public StockException(ErrorCode errorCode, String additionalMessage) {
        super(errorCode, additionalMessage);
    }
}
