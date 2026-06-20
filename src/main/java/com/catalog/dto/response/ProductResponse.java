package com.catalog.dto.response;

import com.catalog.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents product data returned by the API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer discountPercent;
    private Integer stock;
    private ProductStatus status;
    private Long categoryId;
    private String categoryName;
    private String categorySlug;
    private String brand;
    private List<String> imageUrls;
    private List<String> tags;
    private String attributes;
    private BigDecimal averageRating;
    private Integer reviewCount;
    private Integer soldCount;
    private boolean inStock;
    private boolean discounted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
