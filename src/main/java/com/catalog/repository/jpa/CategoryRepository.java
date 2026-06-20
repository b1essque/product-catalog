package com.catalog.repository.jpa;

import com.catalog.entity.Category;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Provides PostgreSQL access to category entities and category tree reads.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Checks whether a category slug already exists.
     *
     * @param slug Category slug.
     * @return True when the slug is already used.
     */
    boolean existsBySlug(String slug);

    /**
     * Finds a category by slug.
     *
     * @param slug Category slug.
     * @return Optional category for the slug.
     */
    Optional<Category> findBySlug(String slug);

    /**
     * Finds active root categories with child collections loaded.
     *
     * @return Ordered active root categories.
     */
    @EntityGraph(attributePaths = "children")
    List<Category> findByParentIsNullAndActiveTrueOrderBySortOrderAscNameAsc();

    /**
     * Finds a category by identifier with child collections loaded.
     *
     * @param id Category identifier.
     * @return Optional category with children.
     */
    @EntityGraph(attributePaths = "children")
    @Query("select c from Category c where c.id = :id")
    Optional<Category> findByIdWithChildren(@Param("id") Long id);
}
