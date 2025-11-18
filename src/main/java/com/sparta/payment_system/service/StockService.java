package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.response.StockAlertResponse;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.entity.StockAlert;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.ProductRepository;
import com.sparta.payment_system.repository.StockAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService {

    private final ProductRepository productRepository;
    private final StockAlertRepository stockAlertRepository;

    @Transactional
    public void decreaseStock(Long productId, Integer quantity) {
        log.info("Decreasing stock for product {}: -{}", productId, quantity);

        Product product = findProductByIdOrThrow(productId);

        validateProductActive(product);
        validateStockAvailability(product, quantity);

        decreaseProductStock(product, quantity);
        checkAndCreateStockAlert(product);

        log.info("Stock decreased for product {}: new stock = {}", productId, product.getStock());
    }

    @Transactional
    public void increaseStock(Long productId, Integer quantity) {
        log.info("Increasing stock for product {}: +{}", productId, quantity);

        Product product = findProductByIdOrThrow(productId);
        Integer oldStock = product.getStock();

        product.increaseStock(quantity);
        productRepository.save(product);

        handleStockRestoration(product, oldStock);

        log.info("Stock increased for product {}: new stock = {}", productId, product.getStock());
    }

    @Transactional
    public void updateProductStatus(Long productId, Product.ProductStatus newStatus) {
        log.info("Updating product {} status to: {}", productId, newStatus);

        Product product = findProductByIdOrThrow(productId);
        product.setStatus(newStatus);
        productRepository.save(product);

        log.info("Product status updated: {}", productId);
    }

    public List<StockAlertResponse> getPendingStockAlerts() {
        log.debug("Fetching pending stock alerts");
        return stockAlertRepository.findByStatusOrderByCreatedAtAsc(StockAlert.AlertStatus.PENDING).stream()
                .map(StockAlertResponse::from)
                .collect(Collectors.toList());
    }

    public List<StockAlertResponse> getStockAlertsByProduct(Long productId) {
        log.debug("Fetching stock alerts for product: {}", productId);
        return stockAlertRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(StockAlertResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public void resolveStockAlert(Long alertId) {
        log.info("Resolving stock alert: {}", alertId);

        StockAlert alert = findStockAlertByIdOrThrow(alertId);
        alert.resolve();
        stockAlertRepository.save(alert);

        log.info("Stock alert resolved: {}", alertId);
    }

    private void validateProductActive(Product product) {
        if (product.getStatus() != Product.ProductStatus.ACTIVE) {
            throw new StockException(ErrorCode.INVALID_STOCK_QUANTITY,
                    "Product is not active: " + product.getStatus());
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

    private void checkAndCreateStockAlert(Product product) {
        if (isOutOfStock(product)) {
            handleOutOfStock(product);
        } else if (product.isLowStock()) {
            handleLowStock(product);
        }
    }

    private boolean isOutOfStock(Product product) {
        return product.getStock() == 0;
    }

    private void handleOutOfStock(Product product) {
        createStockAlertIfNotExists(product, StockAlert.AlertType.OUT_OF_STOCK,
                "상품이 품절되었습니다.");

        updateProductStatusToOutOfStock(product);
    }

    private void handleLowStock(Product product) {
        String message = String.format("재고가 부족합니다. 현재 재고: %d개, 최소 재고: %d개",
                product.getStock(), product.getMinStockAlert());

        createStockAlertIfNotExists(product, StockAlert.AlertType.LOW_STOCK, message);
    }

    private void handleStockRestoration(Product product, Integer oldStock) {
        if (isStockRestored(oldStock, product.getStock())) {
            String message = String.format("상품 재고가 복구되었습니다. 현재 재고: %d개", product.getStock());
            createStockAlert(product, StockAlert.AlertType.STOCK_RESTORED, message);
        }
    }

    private boolean isStockRestored(Integer oldStock, Integer newStock) {
        return oldStock == 0 && newStock > 0;
    }

    private void updateProductStatusToOutOfStock(Product product) {
        if (product.getStatus() == Product.ProductStatus.ACTIVE) {
            product.setStatus(Product.ProductStatus.OUT_OF_STOCK);
            productRepository.save(product);
            log.info("Product {} status updated to OUT_OF_STOCK", product.getProductId());
        }
    }

    private void createStockAlertIfNotExists(Product product, StockAlert.AlertType alertType, String message) {
        List<StockAlert> recentAlerts = stockAlertRepository.findRecentPendingAlertsByProductAndType(
                product.getProductId(), alertType);

        if (recentAlerts.isEmpty()) {
            createStockAlert(product, alertType, message);
        } else {
            log.debug("Duplicate alert prevented for product {}: {}", product.getProductId(), alertType);
        }
    }

    private void createStockAlert(Product product, StockAlert.AlertType alertType, String message) {
        StockAlert alert = new StockAlert(
                product.getProductId(),
                product.getStock(),
                product.getMinStockAlert(),
                alertType,
                message
        );

        stockAlertRepository.save(alert);
        log.info("Stock alert created - Product: {}, Type: {}", product.getProductId(), alertType);
    }

    private Product findProductByIdOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, String.valueOf(productId)));
    }

    private StockAlert findStockAlertByIdOrThrow(Long alertId) {
        return stockAlertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, String.valueOf(alertId)));
    }
}
