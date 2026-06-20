package com.catalog.exception;

/**
 * Signals that a requested catalog resource does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates an exception with a resource-specific message.
     *
     * @param message Error message exposed to API clients.
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }

    /**
     * Creates a product-not-found exception.
     *
     * @param id Product identifier.
     * @return Resource not found exception for the product.
     */
    public static ResourceNotFoundException product(Long id) {
        return new ResourceNotFoundException("Product not found: id=" + id);
    }

    /**
     * Creates a category-not-found exception.
     *
     * @param id Category identifier.
     * @return Resource not found exception for the category.
     */
    public static ResourceNotFoundException category(Long id) {
        return new ResourceNotFoundException("Category not found: id=" + id);
    }
}
