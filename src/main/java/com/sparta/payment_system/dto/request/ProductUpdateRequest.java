package com.sparta.payment_system.dto.request;

import com.sparta.payment_system.entity.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProductUpdateRequest {

    @Size(max = 255, message = "상품명은 255자를 초과할 수 없습니다.")
    private String name;

    @DecimalMin(value = "0.0", inclusive = false, message = "가격은 0보다 커야 합니다.")
    @Digits(integer = 8, fraction = 2, message = "가격 형식이 올바르지 않습니다.")
    private BigDecimal price;

    @Min(value = 0, message = "재고는 0 이상이어야 합니다.")
    private Integer stock;

    private String description;

    @Size(max = 100, message = "카테고리는 100자를 초과할 수 없습니다.")
    private String category;

    @Min(value = 0, message = "최소 재고 알림 수량은 0 이상이어야 합니다.")
    private Integer minStockAlert;

    private Product.ProductStatus status;
}
