package com.catalog.mapper;

import com.catalog.dto.response.CategoryResponse;
import com.catalog.entity.Category;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies category mapper behavior for hierarchical category responses.
 */
class CategoryMapperTest {

    private final CategoryMapper mapper = Mappers.getMapper(CategoryMapper.class);

    /**
     * Ensures parent and child category data are mapped with parent identifiers.
     */
    @Test
    void mapsCategoryTree() {
        Category parent = Category.builder()
                .id(1L)
                .name("Electronics")
                .slug("electronics")
                .active(true)
                .build();
        Category child = Category.builder()
                .id(2L)
                .name("Laptops")
                .slug("laptops")
                .parent(parent)
                .active(true)
                .build();
        parent.setChildren(List.of(child));

        CategoryResponse response = mapper.toResponse(parent);

        assertThat(response.getSlug()).isEqualTo("electronics");
        assertThat(response.getChildren()).hasSize(1);
        assertThat(response.getChildren().getFirst().getParentId()).isEqualTo(1L);
    }
}
