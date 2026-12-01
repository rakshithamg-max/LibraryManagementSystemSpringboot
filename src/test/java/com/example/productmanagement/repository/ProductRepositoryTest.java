package com.example.productmanagement.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import com.example.productmanagement.entity.Product;

/**
 * Runs the repository queries against an in-memory H2 database (no MySQL needed).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ProductRepositoryTest {

    @Autowired
    private ProductRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        repository.save(new Product(null, "Mouse", "Electronics", new BigDecimal("799.00"), 45));
        repository.save(new Product(null, "Pen", "Stationery", new BigDecimal("85.00"), 4));
        repository.save(new Product(null, "Chair", "Furniture", new BigDecimal("6999.00"), 8));
        repository.save(new Product(null, "Keyboard", "Electronics", new BigDecimal("3499.50"), 12));
    }

    @Test
    void findByPriceGreaterThanEqual_returnsMatches() {
        List<Product> result = repository.findByPriceGreaterThanEqual(new BigDecimal("799.00"));
        assertEquals(3, result.size());
    }

    @Test
    void findByCategoryIgnoreCase_isCaseInsensitive() {
        assertEquals(2, repository.findByCategoryIgnoreCase("ELECTRONICS").size());
    }

    @Test
    void topStock_returnsHighestQuantityFirst_limitedToN() {
        List<Product> top = repository.findTopNByOrderByQuantityDesc(PageRequest.of(0, 2));
        assertEquals(2, top.size());
        assertEquals("Mouse", top.get(0).getProductName());
        assertEquals("Keyboard", top.get(1).getProductName());
    }

    @Test
    void findByQuantityLessThan_returnsLowStock() {
        List<Product> low = repository.findByQuantityLessThan(5);
        assertEquals(1, low.size());
        assertEquals("Pen", low.get(0).getProductName());
    }
}
