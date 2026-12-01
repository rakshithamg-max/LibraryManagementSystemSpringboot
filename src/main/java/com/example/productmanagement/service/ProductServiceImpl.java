package com.example.productmanagement.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.productmanagement.dto.ProductDTO;
import com.example.productmanagement.entity.Product;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.repository.ProductRepository;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {
	private static final BigDecimal MAX_PRICE = new BigDecimal("99999");
    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // ------------------------------------------------------------------ CRUD

    @Override
    public ProductDTO addProduct(ProductDTO dto) {
        validateProduct(dto);
        Product product = new Product();
        applyValues(product, dto);          // ID is never taken from the client; DB generates it
        return toDTO(productRepository.save(product));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getAllProducts() {
        return productRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getProductById(Integer productId) {
        return toDTO(findOrThrow(productId));
    }

    @Override
    public ProductDTO updateProduct(Integer productId, ProductDTO dto) {
        Product existing = findOrThrow(productId);
        validateProduct(dto);
        applyValues(existing, dto);
        return toDTO(productRepository.save(existing));
    }

    @Override
    public void deleteProduct(Integer productId) {
        Product existing = findOrThrow(productId);
        productRepository.delete(existing);
    }

    // --------------------------------------------------------------- Reports

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsByMinPrice(BigDecimal minPrice) {
        if (minPrice == null) {
            throw new IllegalArgumentException("minPrice is required");
        }
        if (minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("minPrice must not be negative");
        }
        return productRepository.findByPriceGreaterThanEqual(minPrice).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsByCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be blank");
        }
        return productRepository.findByCategoryIgnoreCase(category.trim()).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getTopStockProducts(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be a positive number");
        }
        return productRepository.findTopNByOrderByQuantityDesc(PageRequest.of(0, limit))
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getLowStockProducts() {
        return productRepository.findByQuantityLessThan(LOW_STOCK_THRESHOLD)
                .stream().map(this::toDTO).toList();
    }

    // --------------------------------------------------------------- Helpers

    private Product findOrThrow(Integer productId) {
        if (productId == null) {
            throw new IllegalArgumentException("productId is required");
        }
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + productId));
    }

    /** Business-rule validation performed before every save. */
    private void validateProduct(ProductDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Product data is required");
        }
        if (dto.getProductName() == null || dto.getProductName().isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        if (dto.getCategory() == null || dto.getCategory().isBlank()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        if (dto.getPrice() == null || dto.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be greater than 0.00");
        }
        if (dto.getPrice().compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Price must not exceed 99999");
        }
        if (dto.getQuantity() == null || dto.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity must be 0 or more");
        }
    }

    private void applyValues(Product product, ProductDTO dto) {
        product.setProductName(dto.getProductName().trim());
        product.setCategory(dto.getCategory().trim());
        product.setPrice(dto.getPrice());
        product.setQuantity(dto.getQuantity());
    }

    private ProductDTO toDTO(Product product) {
        ProductDTO dto = new ProductDTO(product.getProductId(), product.getProductName(),
                product.getCategory(), product.getPrice(), product.getQuantity());
        dto.setLowStock(product.getQuantity() != null && product.getQuantity() < LOW_STOCK_THRESHOLD);
        return dto;
    }
}
