package com.sparta.payment_system.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    USER_NOT_FOUND("사용자를 찾을 수 없습니다."),
    PRODUCT_NOT_FOUND("상품을 찾을 수 없습니다."),
    ORDER_NOT_FOUND("주문을 찾을 수 없습니다."),
    PAYMENT_NOT_FOUND("결제 정보를 찾을 수 없습니다."),
    REFUND_NOT_FOUND("환불 정보를 찾을 수 없습니다."),

    INSUFFICIENT_STOCK("재고가 부족합니다."),
    INVALID_STOCK_QUANTITY("재고 수량이 올바르지 않습니다."),

    PAYMENT_VERIFICATION_FAILED("결제 검증에 실패했습니다."),
    PAYMENT_AMOUNT_MISMATCH("결제 금액이 일치하지 않습니다."),
    PAYMENT_NOT_COMPLETED("결제가 완료되지 않았습니다."),
    PAYMENT_ALREADY_PROCESSED("이미 처리된 결제입니다."),

    REFUND_AMOUNT_EXCEEDED("환불 금액이 결제 금액을 초과합니다."),
    REFUND_NOT_ALLOWED("환불이 불가능한 상태입니다."),

    PORTONE_API_ERROR("PortOne API 호출 중 오류가 발생했습니다."),
    INVALID_ORDER_STATUS("올바르지 않은 주문 상태입니다."),
    INVALID_PAYMENT_DATA("올바르지 않은 결제 데이터입니다."),

    INTERNAL_SERVER_ERROR("서버 내부 오류가 발생했습니다.");

    private final String message;
}
