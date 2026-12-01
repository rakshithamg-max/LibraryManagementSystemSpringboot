package com.example.productmanagement.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.productmanagement.entity.Product;
import org.springframework.data.jpa.repository.Query;
@Repository
public interface ProductRepository extends JpaRepository<Product, Integer> {

    /** Products whose price is greater than or equal to minPrice. */
    List<Product> findByPriceGreaterThanEqual(BigDecimal minPrice);

    /** Products of a category (case-insensitive match). */
    List<Product> findByCategoryIgnoreCase(String category);

    /**
     * Products ordered by quantity (highest first). Pass PageRequest.of(0, N) to get the top N.
     */
    @Query("SELECT p FROM Product p ORDER BY p.quantity DESC")
    List<Product> findTopNByOrderByQuantityDesc(Pageable pageable);
    
    /** Products with quantity below the given value (used for low-stock logic). */
    List<Product> findByQuantityLessThan(Integer quantity);
}
