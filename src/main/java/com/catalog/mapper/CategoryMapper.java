package com.catalog.mapper;

import com.catalog.dto.request.CreateCategoryRequest;
import com.catalog.dto.response.CategoryResponse;
import com.catalog.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Maps category entities and category API DTOs.
 */
@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface CategoryMapper {

    /**
     * Maps a category entity to an API response.
     *
     * @param category Category entity.
     * @return Category response DTO.
     */
    @Mapping(target = "parentId", source = "parent.id")
    CategoryResponse toResponse(Category category);

    /**
     * Maps a category creation request to a new entity.
     *
     * @param request Category creation payload.
     * @return Category entity ready for optional parent assignment.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Category toEntity(CreateCategoryRequest request);
}
