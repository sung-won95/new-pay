package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.OrderCreateRequest;
import com.sparta.payment_system.dto.response.OrderResponse;
import com.sparta.payment_system.entity.Order;
import com.sparta.payment_system.entity.OrderItem;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.OrderRepository;
import com.sparta.payment_system.repository.ProductRepository;
import com.sparta.payment_system.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService 테스트")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Product testProduct;
    private Order testOrder;

    @BeforeEach
    void setUp() {
        testProduct = new Product();
        testProduct.setProductId(1L);
        testProduct.setName("테스트 상품");
        testProduct.setPrice(new BigDecimal("10000.00"));
        testProduct.setStock(100);
        testProduct.setStatus(Product.ProductStatus.ACTIVE);

        testOrder = new Order();
        testOrder.setOrderId("ORD-12345");
        testOrder.setUserId(1L);
        testOrder.setTotalAmount(new BigDecimal("10000.00"));
        testOrder.setStatus(Order.OrderStatus.PENDING_PAYMENT);
    }

    @Test
    @DisplayName("주문 생성 - 성공")
    void createOrder_Success() {
        // given
        OrderCreateRequest.OrderItemRequest itemRequest =
                new OrderCreateRequest.OrderItemRequest(1L, 2);

        OrderCreateRequest request = new OrderCreateRequest(
                1L,
                List.of(itemRequest)
        );

        given(userRepository.existsById(1L)).willReturn(true);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(orderRepository.save(any(Order.class))).willReturn(testOrder);

        // when
        OrderResponse response = orderService.createOrder(request);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        verify(orderRepository).save(any(Order.class));
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("주문 생성 - 존재하지 않는 사용자")
    void createOrder_UserNotFound() {
        // given
        OrderCreateRequest.OrderItemRequest itemRequest =
                new OrderCreateRequest.OrderItemRequest(1L, 2);

        OrderCreateRequest request = new OrderCreateRequest(
                999L,
                List.of(itemRequest)
        );

        given(userRepository.existsById(999L)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> orderService.createOrder(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("주문 생성 - 재고 부족")
    void createOrder_InsufficientStock() {
        // given
        testProduct.setStock(1);

        OrderCreateRequest.OrderItemRequest itemRequest =
                new OrderCreateRequest.OrderItemRequest(1L, 10);

        OrderCreateRequest request = new OrderCreateRequest(
                1L,
                List.of(itemRequest)
        );

        given(userRepository.existsById(1L)).willReturn(true);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));

        // when & then
        assertThatThrownBy(() -> orderService.createOrder(request))
                .isInstanceOf(StockException.class);
    }

    @Test
    @DisplayName("주문 ID로 조회 - 성공")
    void getOrderById_Success() {
        // given
        given(orderRepository.findById("ORD-12345")).willReturn(Optional.of(testOrder));

        // when
        OrderResponse response = orderService.getOrderById("ORD-12345");

        // then
        assertThat(response).isNotNull();
        assertThat(response.getOrderId()).isEqualTo("ORD-12345");
    }

    @Test
    @DisplayName("사용자별 주문 조회 - 성공")
    void getOrdersByUserId_Success() {
        // given
        given(orderRepository.findByUserId(1L)).willReturn(List.of(testOrder));

        // when
        List<OrderResponse> responses = orderService.getOrdersByUserId(1L);

        // then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getUserId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("주문 상태 변경 - 성공")
    void updateOrderStatus_Success() {
        // given
        given(orderRepository.findById("ORD-12345")).willReturn(Optional.of(testOrder));
        given(orderRepository.save(any(Order.class))).willReturn(testOrder);

        // when
        OrderResponse response = orderService.updateOrderStatus("ORD-12345", Order.OrderStatus.COMPLETED);

        // then
        assertThat(response.getStatus()).isEqualTo(Order.OrderStatus.COMPLETED);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("주문 취소 - 성공")
    void cancelOrder_Success() {
        // given
        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(testProduct);
        orderItem.setQuantity(2);
        orderItem.setPrice(new BigDecimal("10000.00"));

        testOrder.setOrderItems(List.of(orderItem));
        testOrder.setStatus(Order.OrderStatus.PENDING_PAYMENT);

        given(orderRepository.findById("ORD-12345")).willReturn(Optional.of(testOrder));
        given(orderRepository.save(any(Order.class))).willReturn(testOrder);

        // when
        orderService.cancelOrder("ORD-12345");

        // then
        verify(orderRepository).save(any(Order.class));
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("주문 취소 - 완료된 주문은 취소 불가")
    void cancelOrder_CompletedOrderCannotBeCancelled() {
        // given
        testOrder.setStatus(Order.OrderStatus.COMPLETED);
        given(orderRepository.findById("ORD-12345")).willReturn(Optional.of(testOrder));

        // when & then
        assertThatThrownBy(() -> orderService.cancelOrder("ORD-12345"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("완료된 주문은 취소할 수 없습니다");
    }
}
