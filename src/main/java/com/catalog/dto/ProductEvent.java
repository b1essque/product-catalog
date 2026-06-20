package com.catalog.dto;

import com.catalog.enums.ProductEventType;
import com.catalog.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents the product change event payload carried through the outbox and Kafka.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductEvent {

    private String eventId;
    private ProductEventType eventType;
    private LocalDateTime occurredAt;

    private Long productId;
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private ProductStatus status;
    private Long categoryId;
    private String categoryName;
    private String categorySlug;
    private String brand;
    private List<String> imageUrls;
    private List<String> tags;
    private BigDecimal averageRating;
    private Integer reviewCount;
    private Integer soldCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
