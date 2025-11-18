package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.ProductCreateRequest;
import com.sparta.payment_system.dto.request.StockUpdateRequest;
import com.sparta.payment_system.dto.response.ProductResponse;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.ProductRepository;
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
@DisplayName("ProductService 테스트")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new Product();
        testProduct.setProductId(1L);
        testProduct.setName("테스트 상품");
        testProduct.setPrice(new BigDecimal("10000.00"));
        testProduct.setStock(100);
        testProduct.setDescription("테스트 상품 설명");
        testProduct.setCategory("전자제품");
        testProduct.setMinStockAlert(10);
        testProduct.setStatus(Product.ProductStatus.ACTIVE);
    }

    @Test
    @DisplayName("상품 생성 - 성공")
    void createProduct_Success() {
        // given
        ProductCreateRequest request = new ProductCreateRequest(
                "테스트 상품",
                new BigDecimal("10000.00"),
                100,
                "테스트 상품 설명",
                "전자제품",
                10,
                Product.ProductStatus.ACTIVE
        );

        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        ProductResponse response = productService.createProduct(request);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getProductId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("테스트 상품");
        assertThat(response.getPrice()).isEqualTo(new BigDecimal("10000.00"));
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("상품 ID로 조회 - 성공")
    void getProductById_Success() {
        // given
        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));

        // when
        ProductResponse response = productService.getProductById(1L);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getProductId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("테스트 상품");
    }

    @Test
    @DisplayName("상품 ID로 조회 - 존재하지 않는 상품")
    void getProductById_NotFound() {
        // given
        given(productRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> productService.getProductById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("카테고리별 상품 조회 - 성공")
    void getProductsByCategory_Success() {
        // given
        given(productRepository.findByCategory("전자제품")).willReturn(List.of(testProduct));

        // when
        List<ProductResponse> responses = productService.getProductsByCategory("전자제품");

        // then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getCategory()).isEqualTo("전자제품");
    }

    @Test
    @DisplayName("재고 증가 - 성공")
    void increaseStock_Success() {
        // given
        StockUpdateRequest request = new StockUpdateRequest(50);
        testProduct.setStock(150);

        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        ProductResponse response = productService.increaseStock(1L, request);

        // then
        assertThat(response.getStock()).isEqualTo(150);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("재고 감소 - 성공")
    void decreaseStock_Success() {
        // given
        StockUpdateRequest request = new StockUpdateRequest(30);
        testProduct.setStock(70);

        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));
        given(productRepository.save(any(Product.class))).willReturn(testProduct);

        // when
        ProductResponse response = productService.decreaseStock(1L, request);

        // then
        assertThat(response.getStock()).isEqualTo(70);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("재고 감소 - 재고 부족")
    void decreaseStock_InsufficientStock() {
        // given
        StockUpdateRequest request = new StockUpdateRequest(150);
        testProduct.setStock(100);

        given(productRepository.findById(1L)).willReturn(Optional.of(testProduct));

        // when & then
        assertThatThrownBy(() -> productService.decreaseStock(1L, request))
                .isInstanceOf(StockException.class);
    }

    @Test
    @DisplayName("재고 부족 상품 조회 - 성공")
    void getLowStockProducts_Success() {
        // given
        testProduct.setStock(5);
        given(productRepository.findLowStockProducts()).willReturn(List.of(testProduct));

        // when
        List<ProductResponse> responses = productService.getLowStockProducts();

        // then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getIsLowStock()).isTrue();
    }
}
