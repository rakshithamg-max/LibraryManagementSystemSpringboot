package com.example.productmanagement.service;

import java.math.BigDecimal;
import java.util.List;

import com.example.productmanagement.dto.ProductDTO;

public interface ProductService {

    /** Quantity below this value is treated as low stock. */
    int LOW_STOCK_THRESHOLD = 5;

    ProductDTO addProduct(ProductDTO productDTO);

    List<ProductDTO> getAllProducts();

    ProductDTO getProductById(Integer productId);

    ProductDTO updateProduct(Integer productId, ProductDTO productDTO);

    void deleteProduct(Integer productId);

    List<ProductDTO> getProductsByMinPrice(BigDecimal minPrice);

    List<ProductDTO> getProductsByCategory(String category);

    List<ProductDTO> getTopStockProducts(int limit);

    List<ProductDTO> getLowStockProducts();
}
