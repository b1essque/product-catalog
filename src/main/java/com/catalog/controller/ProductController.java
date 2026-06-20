package com.catalog.controller;

import com.catalog.dto.request.CreateProductRequest;
import com.catalog.dto.request.ProductSearchRequest;
import com.catalog.dto.request.UpdateProductRequest;
import com.catalog.dto.response.PageResponse;
import com.catalog.dto.response.ProductResponse;
import com.catalog.dto.response.ProductSearchResponse;
import com.catalog.enums.ProductStatus;
import com.catalog.service.ProductSearchService;
import com.catalog.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes product management, search, autocomplete, stock, and reindexing endpoints.
 */
@Validated
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog CRUD and Elasticsearch search")
public class ProductController {

    private final ProductService productService;
    private final ProductSearchService searchService;

    /**
     * Creates a product in PostgreSQL and schedules an outbox event for Elasticsearch synchronization.
     *
     * @param request Product payload validated from the request body.
     * @return Created product response with HTTP 201 status.
     */
    @PostMapping
    @Operation(summary = "Create product in PostgreSQL and enqueue outbox event")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    /**
     * Retrieves a product by its PostgreSQL identifier.
     *
     * @param id Product identifier.
     * @return Product response for the requested identifier.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get product by PostgreSQL ID")
    public ProductResponse getById(@PathVariable Long id) {
        return productService.getById(id);
    }

    /**
     * Retrieves a product by its unique SKU.
     *
     * @param sku Product SKU.
     * @return Product response for the requested SKU.
     */
    @GetMapping("/sku/{sku}")
    @Operation(summary = "Get product by SKU")
    public ProductResponse getBySku(@PathVariable String sku) {
        return productService.getBySku(sku);
    }

    /**
     * Updates mutable product fields and schedules an outbox event for the search index.
     *
     * @param id Product identifier.
     * @param request Product update payload.
     * @return Updated product response.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update product and enqueue outbox event")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    /**
     * Deletes a product and schedules index deletion through the outbox pipeline.
     *
     * @param id Product identifier.
     * @return Empty HTTP 204 response.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product and remove it from Elasticsearch through outbox")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Changes the product lifecycle status.
     *
     * @param id Product identifier.
     * @param status New product status.
     * @return Empty HTTP 200 response.
     */
    @PatchMapping("/{id}/status")
    @Operation(summary = "Change product status")
    public ResponseEntity<Void> updateStatus(@PathVariable Long id, @RequestParam ProductStatus status) {
        productService.updateStatus(id, status);
        return ResponseEntity.ok().build();
    }

    /**
     * Atomically decrements available product stock and records sold units.
     *
     * @param id Product identifier.
     * @param quantity Positive quantity to subtract from stock.
     * @return Empty HTTP 200 response.
     */
    @PatchMapping("/{id}/stock/decrement")
    @Operation(summary = "Atomically decrement stock")
    public ResponseEntity<Void> decrementStock(@PathVariable Long id, @RequestParam @Min(1) int quantity) {
        productService.decrementStock(id, quantity);
        return ResponseEntity.ok().build();
    }

    /**
     * Retrieves products belonging to a category from PostgreSQL.
     *
     * @param categoryId Category identifier.
     * @param page Zero-based page number.
     * @param size Requested page size capped at 100.
     * @return Paginated product response.
     */
    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Get products by category from PostgreSQL")
    public PageResponse<ProductResponse> getByCategory(
            @PathVariable Long categoryId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {
        return productService.getByCategory(categoryId, page, Math.min(size, 100));
    }

    /**
     * Runs Elasticsearch full-text search with filters, sorting, pagination, and facets.
     *
     * @param request Search request populated from query parameters.
     * @return Search result page with products and facet buckets.
     */
    @GetMapping("/search")
    @Operation(summary = "Full-text search with filters and facets")
    public ProductSearchResponse search(@Valid ProductSearchRequest request) {
        return searchService.search(request);
    }

    /**
     * Returns autocomplete suggestions for product names.
     *
     * @param q Prefix typed by the user.
     * @param size Maximum number of suggestions to return.
     * @return Distinct suggestion strings.
     */
    @GetMapping("/suggest")
    @Operation(summary = "Autocomplete suggestions")
    public List<String> suggest(@RequestParam String q, @RequestParam(defaultValue = "10") @Min(1) int size) {
        return searchService.suggest(q, size);
    }

    /**
     * Starts a full asynchronous reindex from PostgreSQL to Elasticsearch.
     *
     * @return Accepted response confirming that reindexing was started.
     */
    @PostMapping("/admin/reindex")
    @Operation(summary = "Reindex all products from PostgreSQL to Elasticsearch")
    public ResponseEntity<String> reindex() {
        productService.reindexAll();
        return ResponseEntity.accepted().body("Reindex started");
    }
}
