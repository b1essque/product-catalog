package com.catalog.dto.request;

import com.catalog.enums.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Carries product search criteria, filters, sorting, and pagination options.
 */
@Data
public class ProductSearchRequest {

    private String query;
    private String categorySlug;
    private String brand;
    private List<String> tags = new ArrayList<>();
    private Boolean inStock;
    private Boolean discounted;
    private ProductStatus status = ProductStatus.ACTIVE;

    @DecimalMin("0.00")
    private BigDecimal minPrice;

    @DecimalMin("0.00")
    private BigDecimal maxPrice;

    @DecimalMin("0.00")
    private BigDecimal minRating;

    private String sortBy = "created_desc";

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;
}
