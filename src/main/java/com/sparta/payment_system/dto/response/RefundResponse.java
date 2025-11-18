package com.sparta.payment_system.dto.response;

import com.sparta.payment_system.entity.Refund;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class RefundResponse {

    private Long refundId;
    private Long paymentId;
    private BigDecimal amount;
    private String reason;
    private Refund.RefundStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime processedAt;

    public static RefundResponse from(Refund refund) {
        return new RefundResponse(
                refund.getRefundId(),
                refund.getPayment() != null ? refund.getPayment().getPaymentId() : null,
                refund.getAmount(),
                refund.getReason(),
                refund.getStatus(),
                refund.getRequestedAt(),
                refund.getProcessedAt()
        );
    }
}
