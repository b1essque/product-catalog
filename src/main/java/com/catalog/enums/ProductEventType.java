package com.catalog.enums;

/**
 * Describes product event types emitted through the outbox pipeline.
 */
public enum ProductEventType {
    /**
     * Product was created in the source database.
     */
    PRODUCT_CREATED,

    /**
     * Product searchable data was updated.
     */
    PRODUCT_UPDATED,

    /**
     * Product was deleted from the source database.
     */
    PRODUCT_DELETED,

    /**
     * Product price changed.
     */
    PRICE_CHANGED,

    /**
     * Product stock changed.
     */
    STOCK_CHANGED
}
