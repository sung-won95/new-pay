package com.sparta.payment_system.dto.response;

import com.sparta.payment_system.entity.Payment;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class PaymentResponse {

    private Long paymentId;
    private String orderId;
    private String impUid;
    private BigDecimal amount;
    private Payment.PaymentStatus status;
    private String paymentMethod;
    private LocalDateTime paidAt;

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getPaymentId(),
                payment.getOrder() != null ? payment.getOrder().getOrderId() : null,
                payment.getImpUid(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getPaymentMethod(),
                payment.getPaidAt()
        );
    }
}
