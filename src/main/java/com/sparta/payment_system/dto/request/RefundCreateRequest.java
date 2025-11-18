package com.sparta.payment_system.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RefundCreateRequest {

    @NotNull(message = "결제 ID는 필수입니다.")
    private Long paymentId;

    @DecimalMin(value = "0.0", inclusive = false, message = "환불 금액은 0보다 커야 합니다.")
    @Digits(integer = 10, fraction = 2, message = "환불 금액 형식이 올바르지 않습니다.")
    private BigDecimal amount;

    @NotBlank(message = "환불 사유는 필수입니다.")
    @Size(max = 500, message = "환불 사유는 500자를 초과할 수 없습니다.")
    private String reason;

    @Size(max = 100, message = "고객명은 100자를 초과할 수 없습니다.")
    private String customerName;

    @Email(message = "올바른 이메일 형식이 아닙니다.")
    @Size(max = 100, message = "이메일은 100자를 초과할 수 없습니다.")
    private String customerEmail;

    @Size(max = 20, message = "전화번호는 20자를 초과할 수 없습니다.")
    private String customerPhone;
}
