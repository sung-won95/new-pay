package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.response.StockAlertResponse;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.entity.StockAlert;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.ProductRepository;
import com.sparta.payment_system.repository.StockAlertRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("StockService 테스트")
class StockServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockAlertRepository stockAlertRepository;

    @InjectMocks
    private StockService stockService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new Product();
        testProduct.setProductId(1L);
        testProduct.setName("테스트 상품");
        testProduct.setStock(100);
        testProduct.setMinStockAlert(10);
        testProduct.setStatus(Product.ProductStatus.ACTIVE);
    }

    @Test
    @DisplayName("재고 감소 - 성공")
    void decreaseStock_Success() {
        // given
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        stockService.decreaseStock(1L, 30);

        // then
        assertThat(testProduct.getStock()).isEqualTo(70);
        verify(productRepository).save(testProduct);
    }

    @Test
    @DisplayName("재고 감소 - 재고 부족")
    void decreaseStock_InsufficientStock() {
        // given
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));

        // when & then
        assertThatThrownBy(() -> stockService.decreaseStock(1L, 150))
                .isInstanceOf(StockException.class);
    }

    @Test
    @DisplayName("재고 감소 - 비활성화된 상품")
    void decreaseStock_InactiveProduct() {
        // given
        testProduct.setStatus(Product.ProductStatus.INACTIVE);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));

        // when & then
        assertThatThrownBy(() -> stockService.decreaseStock(1L, 10))
                .isInstanceOf(StockException.class);
    }

    @Test
    @DisplayName("재고 증가 - 성공")
    void increaseStock_Success() {
        // given
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        stockService.increaseStock(1L, 50);

        // then
        assertThat(testProduct.getStock()).isEqualTo(150);
        verify(productRepository).save(testProduct);
    }

    @Test
    @DisplayName("재고 부족 알림 생성 - 품절")
    void createStockAlert_OutOfStock() {
        // given
        testProduct.setStock(0);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);
        given(stockAlertRepository.findRecentPendingAlertsByProductAndType(any(), any()))
                .willReturn(List.of());

        // when
        stockService.decreaseStock(1L, 0);

        // then
        verify(stockAlertRepository).save(any(StockAlert.class));
        assertThat(testProduct.getStatus()).isEqualTo(Product.ProductStatus.OUT_OF_STOCK);
    }

    @Test
    @DisplayName("재고 부족 알림 생성 - 재고 부족")
    void createStockAlert_LowStock() {
        // given
        testProduct.setStock(15);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);
        given(stockAlertRepository.findRecentPendingAlertsByProductAndType(any(), any()))
                .willReturn(List.of());

        // when
        stockService.decreaseStock(1L, 10);

        // then
        verify(stockAlertRepository).save(any(StockAlert.class));
    }

    @Test
    @DisplayName("재고 복구 알림 생성")
    void createStockAlert_StockRestored() {
        // given
        testProduct.setStock(0);
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        stockService.increaseStock(1L, 50);

        // then
        verify(stockAlertRepository).save(any(StockAlert.class));
    }

    @Test
    @DisplayName("대기중인 재고 알림 조회")
    void getPendingStockAlerts_Success() {
        // given
        StockAlert alert = new StockAlert(
                1L,
                5,
                10,
                StockAlert.AlertType.LOW_STOCK,
                "재고 부족"
        );

        given(stockAlertRepository.findByStatusOrderByCreatedAtAsc(StockAlert.AlertStatus.PENDING))
                .willReturn(List.of(alert));

        // when
        List<StockAlertResponse> responses = stockService.getPendingStockAlerts();

        // then
        assertThat(responses).hasSize(1);
    }

    @Test
    @DisplayName("상품별 재고 알림 조회")
    void getStockAlertsByProduct_Success() {
        // given
        StockAlert alert = new StockAlert(
                1L,
                5,
                10,
                StockAlert.AlertType.LOW_STOCK,
                "재고 부족"
        );

        given(stockAlertRepository.findByProductIdOrderByCreatedAtDesc(1L))
                .willReturn(List.of(alert));

        // when
        List<StockAlertResponse> responses = stockService.getStockAlertsByProduct(1L);

        // then
        assertThat(responses).hasSize(1);
    }

    @Test
    @DisplayName("재고 알림 해결")
    void resolveStockAlert_Success() {
        // given
        StockAlert alert = new StockAlert(
                1L,
                5,
                10,
                StockAlert.AlertType.LOW_STOCK,
                "재고 부족"
        );
        alert.setAlertId(1L);

        given(stockAlertRepository.findById(1L)).willReturn(Optional.of(alert));
        given(stockAlertRepository.save(any(StockAlert.class))).willReturn(alert);

        // when
        stockService.resolveStockAlert(1L);

        // then
        verify(stockAlertRepository).save(alert);
    }

    @Test
    @DisplayName("존재하지 않는 상품 조회")
    void findProductById_NotFound() {
        // given
        given(productRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> stockService.decreaseStock(999L, 10))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
