package com.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Boots the Product Catalog application and enables asynchronous jobs, Kafka listeners, caching,
 * scheduled outbox processing, and JPA auditing.
 */
@EnableAsync
@EnableKafka
@EnableCaching
@EnableScheduling
@EnableJpaAuditing
@SpringBootApplication
public class ProductCatalogApplication {

    /**
     * Starts the Spring Boot application.
     *
     * @param args Command-line arguments passed to Spring Boot.
     */
    public static void main(String[] args) {
        SpringApplication.run(ProductCatalogApplication.class, args);
    }
}
