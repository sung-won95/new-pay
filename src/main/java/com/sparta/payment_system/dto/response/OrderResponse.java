package com.sparta.payment_system.dto.response;

import com.sparta.payment_system.entity.Order;
import com.sparta.payment_system.entity.OrderItem;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public class OrderResponse {

    private String orderId;
    private Long userId;
    private BigDecimal totalAmount;
    private Order.OrderStatus status;
    private LocalDateTime orderedAt;
    private List<OrderItemResponse> orderItems;

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getOrderItems() != null
                ? order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .collect(Collectors.toList())
                : List.of();

        return new OrderResponse(
                order.getOrderId(),
                order.getUserId(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getOrderedAt(),
                items
        );
    }

    @Getter
    @AllArgsConstructor
    public static class OrderItemResponse {
        private Long orderItemId;
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal price;

        public static OrderItemResponse from(OrderItem orderItem) {
            return new OrderItemResponse(
                    orderItem.getOrderItemId(),
                    orderItem.getProduct() != null ? orderItem.getProduct().getProductId() : null,
                    orderItem.getProduct() != null ? orderItem.getProduct().getName() : null,
                    orderItem.getQuantity(),
                    orderItem.getPrice()
            );
        }
    }
}
