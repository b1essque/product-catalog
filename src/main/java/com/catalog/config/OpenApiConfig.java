package com.catalog.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides OpenAPI metadata for Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Creates the OpenAPI definition exposed by springdoc.
     *
     * @return Product Catalog OpenAPI metadata.
     */
    @Bean
    public OpenAPI productCatalogOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Product Catalog API")
                .version("1.0.0")
                .description("Spring Boot product catalog with PostgreSQL, transactional outbox, Kafka, Redis and Elasticsearch facets."));
    }
}
