package com.catalog.listener;

import com.catalog.dto.ProductEvent;
import com.catalog.entity.ProductDocument;
import com.catalog.enums.ProductEventType;
import com.catalog.repository.elastic.ProductSearchRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes product events from Kafka and applies them to the Elasticsearch product index.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EsSyncListener {

    private final ProductSearchRepository searchRepository;
    private final ObjectMapper objectMapper;

    /**
     * Applies a product event to the Elasticsearch read model and acknowledges the Kafka offset.
     *
     * @param payload Serialized product event payload.
     * @param topic Kafka topic that delivered the message.
     * @param offset Kafka offset of the consumed message.
     * @param ack Manual acknowledgment handle.
     * @throws IllegalStateException When the payload cannot be processed or indexed.
     */
    @KafkaListener(
            topics = "${kafka.topics.product-events}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onProductEvent(
            @Payload String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            Acknowledgment ack) {
        try {
            ProductEvent event = objectMapper.readValue(payload, ProductEvent.class);
            if (event.getEventType() == ProductEventType.PRODUCT_DELETED) {
                searchRepository.deleteById(String.valueOf(event.getProductId()));
            } else {
                searchRepository.save(toDocument(event));
            }
            ack.acknowledge();
            log.info("Synced ES event type={} productId={} topic={} offset={}",
                    event.getEventType(), event.getProductId(), topic, offset);
        } catch (Exception e) {
            log.error("Elasticsearch sync failed for payload={}", payload, e);
            throw new IllegalStateException("Elasticsearch sync failed", e);
        }
    }

    private ProductDocument toDocument(ProductEvent event) {
        return ProductDocument.builder()
                .id(String.valueOf(event.getProductId()))
                .sku(event.getSku())
                .name(event.getName())
                .description(event.getDescription())
                .price(event.getPrice())
                .originalPrice(event.getOriginalPrice())
                .stock(event.getStock())
                .status(event.getStatus())
                .categoryId(event.getCategoryId())
                .categoryName(event.getCategoryName())
                .categorySlug(event.getCategorySlug())
                .brand(event.getBrand())
                .imageUrls(event.getImageUrls())
                .tags(event.getTags())
                .averageRating(event.getAverageRating())
                .reviewCount(event.getReviewCount())
                .soldCount(event.getSoldCount())
                .inStock(event.getStock() != null && event.getStock() > 0)
                .discounted(event.getOriginalPrice() != null
                        && event.getPrice() != null
                        && event.getPrice().compareTo(event.getOriginalPrice()) < 0)
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }
}
