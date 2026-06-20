package com.catalog.service;

import com.catalog.dto.request.CreateProductRequest;
import com.catalog.dto.request.UpdateProductRequest;
import com.catalog.dto.response.PageResponse;
import com.catalog.dto.response.ProductResponse;
import com.catalog.enums.ProductStatus;

/**
 * Defines the transactional product catalog use cases backed by PostgreSQL and the outbox.
 */
public interface ProductService {

    /**
     * Creates a product and writes an outbox event in the same database transaction.
     *
     * @param request Product creation payload.
     * @return Created product response.
     */
    ProductResponse create(CreateProductRequest request);

    /**
     * Retrieves a product by identifier.
     *
     * @param id Product identifier.
     * @return Product response for the requested identifier.
     */
    ProductResponse getById(Long id);

    /**
     * Retrieves a product by SKU.
     *
     * @param sku Product SKU.
     * @return Product response for the requested SKU.
     */
    ProductResponse getBySku(String sku);

    /**
     * Updates a product and writes an outbox event when searchable data changes.
     *
     * @param id Product identifier.
     * @param request Product update payload.
     * @return Updated product response.
     */
    ProductResponse update(Long id, UpdateProductRequest request);

    /**
     * Deletes a product and writes an outbox event for Elasticsearch removal.
     *
     * @param id Product identifier.
     */
    void delete(Long id);

    /**
     * Updates a product status and schedules search index synchronization.
     *
     * @param id Product identifier.
     * @param status New product status.
     */
    void updateStatus(Long id, ProductStatus status);

    /**
     * Atomically decrements product stock and increments sold count.
     *
     * @param id Product identifier.
     * @param quantity Positive quantity to subtract from stock.
     */
    void decrementStock(Long id, int quantity);

    /**
     * Retrieves a page of products for a category.
     *
     * @param categoryId Category identifier.
     * @param page Zero-based page number.
     * @param size Page size.
     * @return Paginated product response.
     */
    PageResponse<ProductResponse> getByCategory(Long categoryId, int page, int size);

    /**
     * Rebuilds the Elasticsearch product index from PostgreSQL source data.
     */
    void reindexAll();
}
