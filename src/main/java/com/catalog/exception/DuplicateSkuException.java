package com.catalog.exception;

/**
 * Signals that a product SKU violates the catalog uniqueness constraint.
 */
public class DuplicateSkuException extends RuntimeException {

    /**
     * Creates an exception for a duplicated SKU.
     *
     * @param sku Duplicate product SKU.
     */
    public DuplicateSkuException(String sku) {
        super("Product with SKU already exists: " + sku);
    }
}
