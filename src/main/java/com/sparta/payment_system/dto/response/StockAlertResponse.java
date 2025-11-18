package com.sparta.payment_system.dto.response;

import com.sparta.payment_system.entity.StockAlert;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class StockAlertResponse {

    private Long alertId;
    private Long productId;
    private String productName;
    private String alertType;
    private Integer currentStock;
    private Integer minStockAlert;
    private String message;
    private Boolean isResolved;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public static StockAlertResponse from(StockAlert stockAlert) {
        return new StockAlertResponse(
                stockAlert.getAlertId(),
                stockAlert.getProduct() != null ? stockAlert.getProduct().getProductId() : null,
                stockAlert.getProduct() != null ? stockAlert.getProduct().getName() : null,
                stockAlert.getAlertType(),
                stockAlert.getCurrentStock(),
                stockAlert.getMinStockAlert(),
                stockAlert.getMessage(),
                stockAlert.getIsResolved(),
                stockAlert.getCreatedAt(),
                stockAlert.getResolvedAt()
        );
    }
}
