package com.sparta.payment_system.controller;

import com.sparta.payment_system.dto.request.ProductCreateRequest;
import com.sparta.payment_system.dto.request.ProductUpdateRequest;
import com.sparta.payment_system.dto.response.ProductResponse;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.entity.StockAlert;
import com.sparta.payment_system.service.ProductService;
import com.sparta.payment_system.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final StockService stockService;

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Product API is working!");
    }

    @PostMapping
    public ResponseEntity<?> createProduct(@RequestBody ProductCreateRequest request) {
        try {
            System.out.println("상품 생성 요청 받음: " + request);
            ProductResponse savedProduct = productService.createProduct(request);
            System.out.println("상품 저장 완료: " + savedProduct);
            return ResponseEntity.ok(savedProduct);
        } catch (Exception e) {
            System.err.println("상품 생성 에러: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body("상품 생성 실패: " + e.getMessage());
        }
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        try {
            List<ProductResponse> products = productService.getAllProducts();
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            System.err.println("상품 목록 조회 오류: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        try {
            ProductResponse product = productService.getProductById(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            System.err.println("상품 조회 오류: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable Long id, @RequestBody ProductUpdateRequest request) {
        try {
            ProductResponse updatedProduct = productService.updateProduct(id, request);
            return ResponseEntity.ok(updatedProduct);
        } catch (Exception e) {
            System.err.println("상품 업데이트 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        try {
            productService.deleteProduct(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            System.err.println("상품 삭제 오류: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> searchProducts(@RequestParam String name) {
        try {
            List<ProductResponse> products = productService.searchProductsByName(name);
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            System.err.println("상품 검색 오류: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/price-range")
    public ResponseEntity<List<ProductResponse>> getProductsByPriceRange(
            @RequestParam Double minPrice,
            @RequestParam Double maxPrice) {
        try {
            List<ProductResponse> products = productService.getProductsByPriceRange(
                    BigDecimal.valueOf(minPrice),
                    BigDecimal.valueOf(maxPrice)
            );
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            System.err.println("가격대별 상품 조회 오류: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/in-stock")
    public ResponseEntity<List<ProductResponse>> getInStockProducts(@RequestParam Integer minStock) {
        try {
            // ProductService에 해당 메서드가 없으므로 category로 조회하는 방식으로 대체
            // TODO: ProductService에 getInStockProducts 메서드 추가 필요
            List<ProductResponse> products = productService.getAllProducts();
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            System.err.println("재고 있는 상품 조회 오류: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    // 테스트용 상품 생성 API
    @PostMapping("/test-data")
    public ResponseEntity<String> createTestProducts() {
        try {
            ProductCreateRequest testProduct = new ProductCreateRequest();
            testProduct.setName("스파르타 티셔츠 (화이트, M)");
            testProduct.setPrice(BigDecimal.valueOf(1000));
            testProduct.setStock(100);
            testProduct.setDescription("부드러운 코튼 100% 티셔츠. 데일리로 착용하기 좋은 베이직 핏.");
            testProduct.setStatus(Product.ProductStatus.ACTIVE);
            testProduct.setMinStockAlert(5);
            testProduct.setCategory("의류");

            productService.createProduct(testProduct);

            return ResponseEntity.ok("테스트 상품이 생성되었습니다.");
        } catch (Exception e) {
            System.err.println("테스트 상품 생성 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body("테스트 상품 생성 실패: " + e.getMessage());
        }
    }

    // 디버깅용 상품 정보 조회 API
    @GetMapping("/{id}/debug")
    public ResponseEntity<String> debugProduct(@PathVariable Long id) {
        try {
            ProductResponse product = productService.getProductById(id);
            String debugInfo = String.format(
                "Product Debug Info:\n" +
                "ID: %d\n" +
                "Name: %s\n" +
                "Stock: %d\n" +
                "Status: %s\n" +
                "CreatedAt: %s\n" +
                "UpdatedAt: %s",
                product.getProductId(),
                product.getName(),
                product.getStock(),
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt()
            );

            return ResponseEntity.ok(debugInfo);
        } catch (Exception e) {
            System.err.println("상품 디버그 정보 조회 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("디버그 정보 조회 실패: " + e.getMessage());
        }
    }

    // ========== 재고 관리 API ==========

    /**
     * 상품 재고 차감
     */
    @PostMapping("/{id}/stock/decrease")
    public ResponseEntity<String> decreaseStock(@PathVariable Long id, @RequestParam int quantity) {
        try {
            System.out.println("재고 차감 API 호출 - Product ID: " + id + ", Quantity: " + quantity);

            if (quantity <= 0) {
                return ResponseEntity.badRequest().body("차감할 수량은 0보다 커야 합니다.");
            }

            boolean success = stockService.decreaseStock(id, quantity);
            if (success) {
                return ResponseEntity.ok("재고 차감이 완료되었습니다. 차감 수량: " + quantity);
            } else {
                return ResponseEntity.badRequest().body("재고 차감에 실패했습니다.");
            }

        } catch (RuntimeException e) {
            System.err.println("재고 차감 API 오류: " + e.getMessage());
            return ResponseEntity.badRequest().body("재고 차감 실패: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("재고 차감 API 예외: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다: " + e.getMessage());
        }
    }

    /**
     * 상품 재고 증가
     */
    @PostMapping("/{id}/stock/increase")
    public ResponseEntity<String> increaseStock(@PathVariable Long id, @RequestParam int quantity) {
        try {
            System.out.println("재고 증가 API 호출 - Product ID: " + id + ", Quantity: " + quantity);

            if (quantity <= 0) {
                return ResponseEntity.badRequest().body("증가할 수량은 0보다 커야 합니다.");
            }

            boolean success = stockService.increaseStock(id, quantity);
            if (success) {
                return ResponseEntity.ok("재고 증가가 완료되었습니다. 증가 수량: " + quantity);
            } else {
                return ResponseEntity.badRequest().body("재고 증가에 실패했습니다.");
            }

        } catch (RuntimeException e) {
            System.err.println("재고 증가 API 오류: " + e.getMessage());
            return ResponseEntity.badRequest().body("재고 증가 실패: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("재고 증가 API 예외: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다: " + e.getMessage());
        }
    }

    /**
     * 상품 상태 변경
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<String> updateProductStatus(@PathVariable Long id, @RequestParam String status) {
        try {
            System.out.println("상품 상태 변경 API 호출 - Product ID: " + id + ", Status: " + status);

            Product.ProductStatus newStatus;
            try {
                newStatus = Product.ProductStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body("유효하지 않은 상태입니다. 가능한 상태: ACTIVE, OUT_OF_STOCK, DISCONTINUED, INACTIVE");
            }

            boolean success = stockService.updateProductStatus(id, newStatus);
            if (success) {
                return ResponseEntity.ok("상품 상태가 변경되었습니다. 새로운 상태: " + newStatus.getDescription());
            } else {
                return ResponseEntity.badRequest().body("상품 상태 변경에 실패했습니다.");
            }

        } catch (RuntimeException e) {
            System.err.println("상품 상태 변경 API 오류: " + e.getMessage());
            return ResponseEntity.badRequest().body("상품 상태 변경 실패: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("상품 상태 변경 API 예외: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다: " + e.getMessage());
        }
    }

    /**
     * 재고 부족 상품 조회
     */
    @GetMapping("/low-stock")
    public ResponseEntity<List<ProductResponse>> getLowStockProducts() {
        try {
            System.out.println("재고 부족 상품 조회 API 호출");

            List<ProductResponse> lowStockProducts = productService.getLowStockProducts();
            return ResponseEntity.ok(lowStockProducts);

        } catch (Exception e) {
            System.err.println("재고 부족 상품 조회 API 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 상태의 상품 조회
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<ProductResponse>> getProductsByStatus(@PathVariable String status) {
        try {
            System.out.println("상태별 상품 조회 API 호출 - Status: " + status);

            Product.ProductStatus productStatus;
            try {
                productStatus = Product.ProductStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body(null);
            }

            List<ProductResponse> products = productService.getProductsByStatus(productStatus);
            return ResponseEntity.ok(products);

        } catch (Exception e) {
            System.err.println("상태별 상품 조회 API 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ========== 재고 알림 API ==========

    /**
     * 대기중인 재고 알림 조회
     */
    @GetMapping("/stock-alerts/pending")
    public ResponseEntity<List<StockAlert>> getPendingStockAlerts() {
        try {
            System.out.println("대기중인 재고 알림 조회 API 호출");

            List<StockAlert> alerts = stockService.getPendingStockAlerts();
            return ResponseEntity.ok(alerts);

        } catch (Exception e) {
            System.err.println("대기중인 재고 알림 조회 API 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 상품의 재고 알림 조회
     */
    @GetMapping("/{id}/stock-alerts")
    public ResponseEntity<List<StockAlert>> getStockAlertsByProduct(@PathVariable Long id) {
        try {
            System.out.println("상품별 재고 알림 조회 API 호출 - Product ID: " + id);

            List<StockAlert> alerts = stockService.getStockAlertsByProduct(id);
            return ResponseEntity.ok(alerts);

        } catch (Exception e) {
            System.err.println("상품별 재고 알림 조회 API 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 재고 알림 해결 처리
     */
    @PutMapping("/stock-alerts/{alertId}/resolve")
    public ResponseEntity<String> resolveStockAlert(@PathVariable Long alertId) {
        try {
            System.out.println("재고 알림 해결 API 호출 - Alert ID: " + alertId);

            boolean success = stockService.resolveStockAlert(alertId);
            if (success) {
                return ResponseEntity.ok("재고 알림이 해결 처리되었습니다.");
            } else {
                return ResponseEntity.badRequest().body("재고 알림 해결에 실패했습니다.");
            }

        } catch (RuntimeException e) {
            System.err.println("재고 알림 해결 API 오류: " + e.getMessage());
            return ResponseEntity.badRequest().body("재고 알림 해결 실패: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("재고 알림 해결 API 예외: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다: " + e.getMessage());
        }
    }
}
