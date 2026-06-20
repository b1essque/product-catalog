package com.catalog.outbox;

import com.catalog.entity.OutboxEvent;
import com.catalog.enums.OutboxStatus;
import com.catalog.repository.jpa.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Publishes pending transactional outbox events to Kafka and manages retry lifecycle.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${kafka.topics.product-events}")
    private String productEventsTopic;

    /**
     * Publishes pending outbox events to Kafka in creation order.
     */
    @Scheduled(fixedDelayString = "${catalog.outbox.relay-delay-ms:5000}")
    @Transactional
    public void relay() {
        List<OutboxEvent> pending = outboxRepository.findByStatusOrderByCreatedAtAsc(
                OutboxStatus.PENDING,
                PageRequest.of(0, BATCH_SIZE));

        for (OutboxEvent event : pending) {
            publish(event);
        }
    }

    /**
     * Moves retryable failed outbox events back to pending status.
     */
    @Scheduled(fixedDelayString = "${catalog.outbox.failed-retry-delay-ms:60000}")
    @Transactional
    public void retryFailedEvents() {
        int retryable = outboxRepository.returnRetryableFailuresToPending(
                OutboxStatus.FAILED,
                OutboxStatus.PENDING,
                MAX_RETRIES);
        if (retryable > 0) {
            log.info("Returned {} retryable outbox events to PENDING", retryable);
        }
    }

    /**
     * Deletes old successfully published outbox events.
     */
    @Scheduled(cron = "${catalog.outbox.cleanup-cron:0 0 2 * * *}")
    @Transactional
    public void cleanup() {
        int deleted = outboxRepository.deleteSentOlderThan(OutboxStatus.SENT, LocalDateTime.now().minusDays(7));
        if (deleted > 0) {
            log.info("Deleted {} old SENT outbox events", deleted);
        }
    }

    private void publish(OutboxEvent event) {
        try {
            kafkaTemplate.send(productEventsTopic, event.getAggregateId(), event.getPayload()).get();
            event.setStatus(OutboxStatus.SENT);
            event.setPublishedAt(LocalDateTime.now());
            event.setErrorMessage(null);
        } catch (Exception e) {
            event.setRetryCount(event.getRetryCount() + 1);
            event.setErrorMessage(e.getMessage());
            if (event.getRetryCount() >= MAX_RETRIES) {
                event.setStatus(OutboxStatus.FAILED);
            }
            log.error("Failed to publish outbox event id={}", event.getId(), e);
        }
    }
}
