package com.catalog.repository.jpa;

import com.catalog.entity.OutboxEvent;
import com.catalog.enums.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Provides PostgreSQL access to transactional outbox events.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * Finds outbox events by status ordered by creation time.
     *
     * @param status Outbox status filter.
     * @param pageable Page request limiting the relay batch.
     * @return Ordered outbox events.
     */
    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatus status, Pageable pageable);

    /**
     * Returns failed events with remaining retry attempts to pending status.
     *
     * @param failed Failed status value.
     * @param pending Pending status value.
     * @param maxRetries Maximum retry count before a failure becomes terminal.
     * @return Number of updated outbox rows.
     */
    @Modifying
    @Query("""
            update OutboxEvent e
            set e.status = :pending, e.errorMessage = null
            where e.status = :failed and e.retryCount < :maxRetries
            """)
    int returnRetryableFailuresToPending(
            @Param("failed") OutboxStatus failed,
            @Param("pending") OutboxStatus pending,
            @Param("maxRetries") int maxRetries);

    /**
     * Deletes sent events older than the retention threshold.
     *
     * @param status Sent status value.
     * @param threshold Oldest allowed published timestamp.
     * @return Number of deleted outbox rows.
     */
    @Modifying
    @Query("delete from OutboxEvent e where e.status = :status and e.publishedAt < :threshold")
    int deleteSentOlderThan(@Param("status") OutboxStatus status, @Param("threshold") LocalDateTime threshold);
}
