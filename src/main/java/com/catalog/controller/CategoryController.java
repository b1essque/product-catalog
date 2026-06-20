package com.catalog.controller;

import com.catalog.dto.request.CreateCategoryRequest;
import com.catalog.dto.response.CategoryResponse;
import com.catalog.entity.Category;
import com.catalog.exception.DuplicateSlugException;
import com.catalog.exception.ResourceNotFoundException;
import com.catalog.mapper.CategoryMapper;
import com.catalog.repository.jpa.CategoryRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes category tree management endpoints.
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Category tree management")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    /**
     * Retrieves active root categories together with their direct children.
     *
     * @return Active root category tree ordered for catalog display.
     */
    @GetMapping
    @Cacheable("categories")
    @Operation(summary = "Get active root categories with children")
    public List<CategoryResponse> getRoots() {
        return categoryRepository.findByParentIsNullAndActiveTrueOrderBySortOrderAscNameAsc()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    /**
     * Retrieves a category by identifier with its children.
     *
     * @param id Category identifier.
     * @return Category response for the requested identifier.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID")
    public CategoryResponse getById(@PathVariable Long id) {
        return categoryRepository.findByIdWithChildren(id)
                .map(categoryMapper::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.category(id));
    }

    /**
     * Creates a category and optionally attaches it to an existing parent category.
     *
     * @param request Category creation payload.
     * @return Created category response with HTTP 201 status.
     */
    @PostMapping
    @CacheEvict(value = "categories", allEntries = true)
    @Operation(summary = "Create category")
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new DuplicateSlugException(request.getSlug());
        }

        Category category = categoryMapper.toEntity(request);
        if (request.getParentId() != null) {
            Category parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> ResourceNotFoundException.category(request.getParentId()));
            category.setParent(parent);
        }
        Category saved = categoryRepository.save(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryMapper.toResponse(saved));
    }

    /**
     * Soft-deactivates a category so it no longer appears in active catalog navigation.
     *
     * @param id Category identifier.
     * @return Empty HTTP 204 response.
     */
    @DeleteMapping("/{id}")
    @CacheEvict(value = "categories", allEntries = true)
    @Operation(summary = "Deactivate category")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.category(id));
        category.setActive(false);
        categoryRepository.save(category);
        return ResponseEntity.noContent().build();
    }
}
