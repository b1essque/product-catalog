package com.catalog.exception;

/**
 * Signals that a category slug violates the category uniqueness constraint.
 */
public class DuplicateSlugException extends RuntimeException {

    /**
     * Creates an exception for a duplicated category slug.
     *
     * @param slug Duplicate category slug.
     */
    public DuplicateSlugException(String slug) {
        super("Category with slug already exists: " + slug);
    }
}
