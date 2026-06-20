package com.catalog.enums;

/**
 * Describes the publication lifecycle of a transactional outbox event.
 */
public enum OutboxStatus {
    /**
     * Event is waiting to be published to Kafka.
     */
    PENDING,

    /**
     * Event was successfully published to Kafka.
     */
    SENT,

    /**
     * Event failed publishing after exhausting retry attempts.
     */
    FAILED
}
