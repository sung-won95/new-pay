package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.ProductCreateRequest;
import com.sparta.payment_system.dto.request.ProductUpdateRequest;
import com.sparta.payment_system.dto.request.StockUpdateRequest;
import com.sparta.payment_system.dto.response.ProductResponse;
import com.sparta.payment_system.entity.Product;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.exception.StockException;
import com.sparta.payment_system.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        log.info("Creating product: {}", request.getName());

        Product product = new Product();
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setMinStockAlert(request.getMinStockAlert());
        product.setStatus(request.getStatus() != null ? request.getStatus() : Product.ProductStatus.ACTIVE);

        Product savedProduct = productRepository.save(product);
        log.info("Product created with ID: {}", savedProduct.getProductId());

        return ProductResponse.from(savedProduct);
    }

    public ProductResponse getProductById(Long productId) {
        log.debug("Fetching product with ID: {}", productId);
        Product product = findProductByIdOrThrow(productId);
        return ProductResponse.from(product);
    }

    public List<ProductResponse> getAllProducts() {
        log.debug("Fetching all products");
        return productRepository.findAll().stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsByCategory(String category) {
        log.debug("Fetching products by category: {}", category);
        return productRepository.findByCategory(category).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsByStatus(Product.ProductStatus status) {
        log.debug("Fetching products by status: {}", status);
        return productRepository.findByStatus(status).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> searchProductsByName(String keyword) {
        log.debug("Searching products by keyword: {}", keyword);
        return productRepository.findByNameContaining(keyword).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getLowStockProducts() {
        log.debug("Fetching low stock products");
        return productRepository.findLowStockProducts().stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsInStockByCategory(String category) {
        log.debug("Fetching in-stock products by category: {}", category);
        return productRepository.findInStockProductsByCategory(category).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        log.debug("Fetching products in price range: {} - {}", minPrice, maxPrice);
        return productRepository.findByPriceBetween(minPrice, maxPrice).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, ProductUpdateRequest request) {
        log.info("Updating product with ID: {}", productId);

        Product product = findProductByIdOrThrow(productId);

        updateProductFields(product, request);

        Product updatedProduct = productRepository.save(product);
        log.info("Product updated: {}", productId);

        return ProductResponse.from(updatedProduct);
    }

    @Transactional
    public void deleteProduct(Long productId) {
        log.info("Deleting product with ID: {}", productId);

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, String.valueOf(productId));
        }

        productRepository.deleteById(productId);
        log.info("Product deleted: {}", productId);
    }

    @Transactional
    public ProductResponse increaseStock(Long productId, StockUpdateRequest request) {
        log.info("Increasing stock for product {}: +{}", productId, request.getQuantity());

        Product product = findProductByIdOrThrow(productId);
        product.increaseStock(request.getQuantity());

        Product updatedProduct = productRepository.save(product);
        log.info("Stock increased for product {}: new stock = {}", productId, updatedProduct.getStock());

        return ProductResponse.from(updatedProduct);
    }

    @Transactional
    public ProductResponse decreaseStock(Long productId, StockUpdateRequest request) {
        log.info("Decreasing stock for product {}: -{}", productId, request.getQuantity());

        Product product = findProductByIdOrThrow(productId);

        if (!product.decreaseStock(request.getQuantity())) {
            throw new StockException(ErrorCode.INSUFFICIENT_STOCK,
                    String.format("Product: %s, Required: %d, Available: %d",
                            product.getName(), request.getQuantity(), product.getStock()));
        }

        Product updatedProduct = productRepository.save(product);
        log.info("Stock decreased for product {}: new stock = {}", productId, updatedProduct.getStock());

        return ProductResponse.from(updatedProduct);
    }

    private Product findProductByIdOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, String.valueOf(productId)));
    }

    private void updateProductFields(Product product, ProductUpdateRequest request) {
        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getStock() != null) {
            product.setStock(request.getStock());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getCategory() != null) {
            product.setCategory(request.getCategory());
        }
        if (request.getMinStockAlert() != null) {
            product.setMinStockAlert(request.getMinStockAlert());
        }
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
    }
}
