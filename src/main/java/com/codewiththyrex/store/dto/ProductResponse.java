package com.codewiththyrex.store.dto;

import com.codewiththyrex.store.entity.ClothingCategory;
import com.codewiththyrex.store.entity.Gender;
import com.codewiththyrex.store.entity.Product;
import com.codewiththyrex.store.entity.ProductStock;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String sku,
        Gender gender,
        ClothingCategory category,
        boolean active,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ProductStock> stock
) {
    /** urlBuilder turns the stored image key into a public URL (null key -> null URL). */
    public static ProductResponse from(Product product, Function<String, String> urlBuilder) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getSku(),
                product.getGender(),
                product.getCategory(),
                product.isActive(),
                urlBuilder.apply(product.getImageKey()),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getStock()
        );
    }
}