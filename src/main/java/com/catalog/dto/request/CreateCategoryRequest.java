package com.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Carries category creation data from API clients.
 */
@Data
public class CreateCategoryRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 120)
    private String slug;

    @Size(max = 500)
    private String description;

    private Long parentId;
    private Integer sortOrder = 0;
}
