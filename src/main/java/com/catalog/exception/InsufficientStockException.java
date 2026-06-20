package com.catalog.exception;

/**
 * Signals that a stock mutation requested more units than are currently available.
 */
public class InsufficientStockException extends RuntimeException {

    /**
     * Creates an exception describing a failed stock decrement.
     *
     * @param productId Product identifier.
     * @param requested Requested quantity.
     * @param available Available quantity.
     */
    public InsufficientStockException(Long productId, int requested, int available) {
        super("Insufficient stock for product id=%d: requested=%d, available=%d"
                .formatted(productId, requested, available));
    }
}
