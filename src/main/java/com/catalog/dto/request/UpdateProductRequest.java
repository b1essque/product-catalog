package com.catalog.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carries partial product update data from API clients.
 */
@Data
public class UpdateProductRequest {

    @Size(min = 2, max = 255)
    private String name;

    @Size(max = 5000)
    private String description;

    @DecimalMin(value = "0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @Digits(integer = 10, fraction = 2)
    private BigDecimal originalPrice;

    @Min(0)
    private Integer stock;

    private Long categoryId;

    @Size(max = 100)
    private String brand;

    private List<String> imageUrls;

    @Size(max = 10)
    private List<String> tags;

    private String attributes;
}
