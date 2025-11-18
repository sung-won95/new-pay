package com.sparta.payment_system.dto.response;

import com.sparta.payment_system.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ProductResponse {

    private Long productId;
    private String name;
    private BigDecimal price;
    private Integer stock;
    private String description;
    private Product.ProductStatus status;
    private Integer minStockAlert;
    private String category;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isLowStock;

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getProductId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                product.getDescription(),
                product.getStatus(),
                product.getMinStockAlert(),
                product.getCategory(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.isLowStock()
        );
    }
}
