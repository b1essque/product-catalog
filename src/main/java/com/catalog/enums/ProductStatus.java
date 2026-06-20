package com.catalog.enums;

/**
 * Describes the lifecycle status of a product in the catalog.
 */
public enum ProductStatus {
    /**
     * Product is visible and available for normal catalog operations.
     */
    ACTIVE,

    /**
     * Product is hidden without being permanently archived.
     */
    INACTIVE,

    /**
     * Product is retained for history but excluded from normal catalog views.
     */
    ARCHIVED,

    /**
     * Product has no available stock.
     */
    OUT_OF_STOCK
}
