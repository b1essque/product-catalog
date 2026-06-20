package com.catalog.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Carries product creation data from API clients.
 */
@Data
public class CreateProductRequest {

    @NotBlank(message = "SKU is required")
    @Size(max = 100)
    private String sku;

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 255, message = "Name must be 2-255 chars")
    private String name;

    @Size(max = 5000)
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be positive")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @Digits(integer = 10, fraction = 2)
    private BigDecimal originalPrice;

    @NotNull
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @Size(max = 100)
    private String brand;

    private List<String> imageUrls = new ArrayList<>();

    @Size(max = 10, message = "Maximum 10 tags")
    private List<String> tags = new ArrayList<>();

    private String attributes;
}
