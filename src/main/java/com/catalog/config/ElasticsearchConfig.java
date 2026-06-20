package com.catalog.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.elasticsearch.client.RestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Elasticsearch Java client with Jackson support for Java time values.
 */
@Configuration
public class ElasticsearchConfig {

    /**
     * Creates the Elasticsearch client used by low-level search requests.
     *
     * @param restClient Spring Boot managed REST client.
     * @param objectMapper Application object mapper used as the base mapper.
     * @return Elasticsearch client configured with a JavaTime-aware JSON mapper.
     */
    @Bean
    public ElasticsearchClient elasticsearchClient(RestClient restClient, ObjectMapper objectMapper) {
        ObjectMapper elasticsearchMapper = objectMapper.copy()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return new ElasticsearchClient(new RestClientTransport(
                restClient,
                new JacksonJsonpMapper(elasticsearchMapper)
        ));
    }
}
