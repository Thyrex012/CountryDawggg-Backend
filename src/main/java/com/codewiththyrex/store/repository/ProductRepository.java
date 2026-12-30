package com.codewiththyrex.store.repository;

import com.codewiththyrex.store.entity.ClothingCategory;
import com.codewiththyrex.store.entity.Gender;
import com.codewiththyrex.store.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByPriceLessThanEqual(BigDecimal maxPrice);
    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    // Search products by name, case-insensitive, partial match
    List<Product> findByNameContainingIgnoreCase(String keyword);

    List<Product> findByActiveTrue();

    long countByGenderAndCategory(Gender gender, ClothingCategory category);

    boolean existsByName(String name);


    Long id(Long id);
}