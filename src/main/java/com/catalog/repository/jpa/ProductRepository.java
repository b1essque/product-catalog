package com.catalog.repository.jpa;

import com.catalog.entity.Product;
import com.catalog.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Provides PostgreSQL access to product entities and stock mutation queries.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Finds a product by SKU.
     *
     * @param sku Product SKU.
     * @return Optional product for the SKU.
     */
    Optional<Product> findBySku(String sku);

    /**
     * Checks whether a product SKU already exists.
     *
     * @param sku Product SKU.
     * @return True when the SKU is already used.
     */
    boolean existsBySku(String sku);

    /**
     * Finds products by category identifier.
     *
     * @param categoryId Category identifier.
     * @param pageable Page request.
     * @return Page of products in the category.
     */
    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    /**
     * Finds products by lifecycle status.
     *
     * @param status Product status filter.
     * @param pageable Page request.
     * @return Page of products with the requested status.
     */
    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    /**
     * Finds a product by identifier with category eagerly loaded.
     *
     * @param id Product identifier.
     * @return Optional product with category data.
     */
    @EntityGraph(attributePaths = "category")
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    /**
     * Finds a product by identifier using pessimistic write locking.
     *
     * @param id Product identifier.
     * @return Optional locked product.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    /**
     * Finds products by category, status, and inclusive price range.
     *
     * @param categoryId Category identifier.
     * @param status Product status filter.
     * @param minPrice Minimum price.
     * @param maxPrice Maximum price.
     * @param pageable Page request.
     * @return Page of matching products.
     */
    @Query("""
            select p from Product p
            where p.category.id = :categoryId
              and p.status = :status
              and p.price between :minPrice and :maxPrice
            """)
    Page<Product> findByCategoryAndStatusAndPriceRange(
            @Param("categoryId") Long categoryId,
            @Param("status") ProductStatus status,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable);

    /**
     * Atomically decrements product stock when enough quantity is available.
     *
     * @param id Product identifier.
     * @param quantity Quantity to subtract.
     * @return Number of updated rows.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.stock = p.stock - :quantity where p.id = :id and p.stock >= :quantity")
    int decrementStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * Increments sold count for a product.
     *
     * @param id Product identifier.
     * @param quantity Quantity to add to sold count.
     * @return Number of updated rows.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.soldCount = p.soldCount + :quantity where p.id = :id")
    int incrementSoldCount(@Param("id") Long id, @Param("quantity") int quantity);
}
