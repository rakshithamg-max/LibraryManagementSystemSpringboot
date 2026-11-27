package com.example.productmanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.productmanagement.dto.ProductDTO;
import com.example.productmanagement.entity.Product;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductServiceImpl service;

    private ProductDTO dto(String name, String category, String price, Integer qty) {
        return new ProductDTO(null, name, category, price == null ? null : new BigDecimal(price), qty);
    }

    @Test
    void addProduct_savesAndReturnsDto() {
        when(repository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setProductId(10);
            return p;
        });
        ProductDTO saved = service.addProduct(dto("  Mouse ", " Electronics ", "799.00", 45));
        assertEquals(10, saved.getProductId());
        assertEquals("Mouse", saved.getProductName());
        assertEquals("Electronics", saved.getCategory());
    }

    @Test
    void addProduct_blankName_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(dto(" ", "Cat", "10", 1)));
        verify(repository, never()).save(any());
    }

    @Test
    void addProduct_blankCategory_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(dto("Name", "", "10", 1)));
    }

    @Test
    void addProduct_zeroPrice_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(dto("Name", "Cat", "0.00", 1)));
    }

    @Test
    void addProduct_negativePrice_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(dto("Name", "Cat", "-5", 1)));
    }

    @Test
    void addProduct_negativeQuantity_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(dto("Name", "Cat", "5", -1)));
    }

    @Test
    void addProduct_zeroQuantity_isAllowed() {
        when(repository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        ProductDTO saved = service.addProduct(dto("Name", "Cat", "5", 0));
        assertEquals(0, saved.getQuantity());
        assertTrue(saved.isLowStock());
    }

    @Test
    void getProductById_notFound_throws() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getProductById(99));
    }

    @Test
    void updateProduct_updatesFields() {
        Product existing = new Product(1, "Old", "OldCat", new BigDecimal("1.00"), 1);
        when(repository.findById(1)).thenReturn(Optional.of(existing));
        when(repository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        ProductDTO updated = service.updateProduct(1, dto("New", "NewCat", "50.50", 20));
        assertEquals("New", updated.getProductName());
        assertEquals(new BigDecimal("50.50"), updated.getPrice());
        assertEquals(20, updated.getQuantity());
    }

    @Test
    void updateProduct_notFound_throws() {
        when(repository.findById(7)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateProduct(7, dto("N", "C", "1", 1)));
    }

    @Test
    void deleteProduct_deletesExisting() {
        Product existing = new Product(1, "A", "B", new BigDecimal("1.00"), 1);
        when(repository.findById(1)).thenReturn(Optional.of(existing));
        service.deleteProduct(1);
        verify(repository).delete(existing);
    }

    @Test
    void deleteProduct_notFound_throws() {
        when(repository.findById(3)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteProduct(3));
    }

    @Test
    void lowStockFlag_isTrueBelowFive_andFalseAtFive() {
        when(repository.findAll()).thenReturn(List.of(
                new Product(1, "A", "C", new BigDecimal("1.00"), 4),
                new Product(2, "B", "C", new BigDecimal("1.00"), 5)));
        List<ProductDTO> all = service.getAllProducts();
        assertTrue(all.get(0).isLowStock());
        assertFalse(all.get(1).isLowStock());
    }

    @Test
    void topStock_nonPositiveLimit_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.getTopStockProducts(0));
        assertThrows(IllegalArgumentException.class, () -> service.getTopStockProducts(-3));
    }

    @Test
    void minPrice_negative_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.getProductsByMinPrice(new BigDecimal("-1")));
    }

    @Test
    void category_blank_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.getProductsByCategory("  "));
    }
}
