package com.example.productmanagement.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.productmanagement.dto.ProductDTO;
import com.example.productmanagement.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // POST /api/v1/products  -> 201 Created
    @PostMapping
    public ResponseEntity<ProductDTO> addProduct(@Valid @RequestBody ProductDTO productDTO) {
        ProductDTO created = productService.addProduct(productDTO);
        return ResponseEntity.created(URI.create("/api/v1/products/" + created.getProductId())).body(created);
    }
    // GET /api/v1/products  -> 200 OK
    @GetMapping
    public ResponseEntity<List<ProductDTO>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    // GET /api/v1/products/{productId}  -> 200 OK / 404
    @GetMapping("/{productId}")
    public ResponseEntity<ProductDTO> getProductById(@PathVariable Integer productId) {
        return ResponseEntity.ok(productService.getProductById(productId));
    }

    // PUT /api/v1/products/{productId}  -> 200 OK / 404 / 400
    @PutMapping("/{productId}")
    public ResponseEntity<ProductDTO> updateProduct(@PathVariable Integer productId,
            @Valid @RequestBody ProductDTO productDTO) {
        return ResponseEntity.ok(productService.updateProduct(productId, productDTO));
    }

    // DELETE /api/v1/products/{productId}  -> 204 No Content / 404
    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Integer productId) {
        productService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }

    // GET /api/v1/products/reports/price?minPrice=100
    @GetMapping("/reports/price")
    public ResponseEntity<List<ProductDTO>> reportByPrice(@RequestParam BigDecimal minPrice) {
        return ResponseEntity.ok(productService.getProductsByMinPrice(minPrice));
    }

    // GET /api/v1/products/reports/category?category=Electronics
    @GetMapping("/reports/category")
    public ResponseEntity<List<ProductDTO>> reportByCategory(@RequestParam String category) {
        return ResponseEntity.ok(productService.getProductsByCategory(category));
    }

    // GET /api/v1/products/reports/top-stock?limit=5
    @GetMapping("/reports/top-stock")
    public ResponseEntity<List<ProductDTO>> reportTopStock(@RequestParam int limit) {
        return ResponseEntity.ok(productService.getTopStockProducts(limit));
    }

    // Extra: GET /api/v1/products/reports/low-stock  (quantity < 5)
    @GetMapping("/reports/low-stock")
    public ResponseEntity<List<ProductDTO>> reportLowStock() {
        return ResponseEntity.ok(productService.getLowStockProducts());
    }
}
