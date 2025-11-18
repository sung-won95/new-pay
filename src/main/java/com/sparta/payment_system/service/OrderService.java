package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.OrderCreateRequest;
import com.sparta.payment_system.dto.response.OrderResponse;
import com.sparta.payment_system.entity.Order;
import com.sparta.payment_system.entity.OrderItem;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.OrderRepository;
import com.sparta.payment_system.repository.ProductRepository;
import com.sparta.payment_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Transactional
    public OrderResponse createOrder(OrderCreateRequest request) {
        log.info("Creating order for user: {}", request.getUserId());

        validateUserExists(request.getUserId());

        Order order = buildOrder(request);
        List<OrderItem> orderItems = buildOrderItems(order, request.getOrderItems());

        order.setOrderItems(orderItems);

        Order savedOrder = orderRepository.save(order);
        log.info("Order created with ID: {}", savedOrder.getOrderId());

        return OrderResponse.from(savedOrder);
    }

    public OrderResponse getOrderById(String orderId) {
        log.debug("Fetching order with ID: {}", orderId);
        Order order = findOrderByIdOrThrow(orderId);
        return OrderResponse.from(order);
    }

    public List<OrderResponse> getOrdersByUserId(Long userId) {
        log.debug("Fetching orders for user: {}", userId);
        return orderRepository.findByUserId(userId).stream()
                .map(OrderResponse::from)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersByStatus(Order.OrderStatus status) {
        log.debug("Fetching orders by status: {}", status);
        return orderRepository.findByStatus(status).stream()
                .map(OrderResponse::from)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getAllOrders() {
        log.debug("Fetching all orders");
        return orderRepository.findAll().stream()
                .map(OrderResponse::from)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersByUserIdAndStatus(Long userId, Order.OrderStatus status) {
        log.debug("Fetching orders for user {} with status {}", userId, status);
        return orderRepository.findByUserIdAndStatus(userId, status).stream()
                .map(OrderResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateOrder(String orderId, Long userId, BigDecimal totalAmount, Order.OrderStatus status) {
        log.info("Updating order with ID: {}", orderId);

        Order order = findOrderByIdOrThrow(orderId);

        if (userId != null) {
            order.setUserId(userId);
        }
        if (totalAmount != null) {
            order.setTotalAmount(totalAmount);
        }
        if (status != null) {
            order.setStatus(status);
        }

        Order updatedOrder = orderRepository.save(order);
        log.info("Order updated: {}", orderId);

        return OrderResponse.from(updatedOrder);
    }

    @Transactional
    public OrderResponse updateOrderStatus(String orderId, Order.OrderStatus status) {
        log.info("Updating order {} status to: {}", orderId, status);

        Order order = findOrderByIdOrThrow(orderId);
        order.setStatus(status);

        Order updatedOrder = orderRepository.save(order);
        log.info("Order status updated: {}", orderId);

        return OrderResponse.from(updatedOrder);
    }

    @Transactional
    public void deleteOrder(String orderId) {
        log.info("Deleting order with ID: {}", orderId);

        Order order = findOrderByIdOrThrow(orderId);
        orderRepository.delete(order);

        log.info("Order deleted: {}", orderId);
    }

    @Transactional
    public void cancelOrder(String orderId) {
        log.info("Cancelling order: {}", orderId);

        Order order = findOrderByIdOrThrow(orderId);

        if (order.getStatus() == Order.OrderStatus.COMPLETED) {
            throw new IllegalStateException("완료된 주문은 취소할 수 없습니다.");
        }

        restoreStock(order.getOrderItems());
        order.setStatus(Order.OrderStatus.CANCELLED);

        orderRepository.save(order);
        log.info("Order cancelled: {}", orderId);
    }

    private Order buildOrder(OrderCreateRequest request) {
        Order order = new Order();
        order.setOrderId(generateOrderId());
        order.setUserId(request.getUserId());
        order.setStatus(Order.OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(BigDecimal.ZERO);

        return order;
    }

    private List<OrderItem> buildOrderItems(Order order, List<OrderCreateRequest.OrderItemRequest> itemRequests) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderCreateRequest.OrderItemRequest itemRequest : itemRequests) {
            Product product = findProductByIdOrThrow(itemRequest.getProductId());

            validateStockAvailability(product, itemRequest.getQuantity());
            decreaseProductStock(product, itemRequest.getQuantity());

            OrderItem orderItem = createOrderItem(order, product, itemRequest.getQuantity());
            orderItems.add(orderItem);

            totalAmount = totalAmount.add(orderItem.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity())));
        }

        order.setTotalAmount(totalAmount);
        return orderItems;
    }

    private OrderItem createOrderItem(Order order, Product product, Integer quantity) {
        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(order);
        orderItem.setProduct(product);
        orderItem.setQuantity(quantity);
        orderItem.setPrice(product.getPrice());

        return orderItem;
    }

    private void validateUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, String.valueOf(userId));
        }
    }

    private void validateStockAvailability(Product product, Integer requiredQuantity) {
        if (product.getStock() < requiredQuantity) {
            throw new StockException(ErrorCode.INSUFFICIENT_STOCK,
                    String.format("Product: %s, Required: %d, Available: %d",
                            product.getName(), requiredQuantity, product.getStock()));
        }
    }

    private void decreaseProductStock(Product product, Integer quantity) {
        if (!product.decreaseStock(quantity)) {
            throw new StockException(ErrorCode.INSUFFICIENT_STOCK, product.getName());
        }
        productRepository.save(product);
    }

    private void restoreStock(List<OrderItem> orderItems) {
        for (OrderItem orderItem : orderItems) {
            Product product = orderItem.getProduct();
            product.increaseStock(orderItem.getQuantity());
            productRepository.save(product);
            log.info("Stock restored for product {}: +{}", product.getProductId(), orderItem.getQuantity());
        }
    }

    private String generateOrderId() {
        return "ORD-" + UUID.randomUUID().toString();
    }

    private Order findOrderByIdOrThrow(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ORDER_NOT_FOUND, orderId));
    }

    private Product findProductByIdOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, String.valueOf(productId)));
    }
}
