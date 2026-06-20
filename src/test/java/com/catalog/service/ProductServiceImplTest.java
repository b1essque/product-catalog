package com.catalog.service;

import com.catalog.dto.request.CreateProductRequest;
import com.catalog.dto.response.ProductResponse;
import com.catalog.entity.Category;
import com.catalog.entity.OutboxEvent;
import com.catalog.entity.Product;
import com.catalog.enums.OutboxStatus;
import com.catalog.enums.ProductEventType;
import com.catalog.mapper.ProductMapper;
import com.catalog.repository.elastic.ProductSearchRepository;
import com.catalog.repository.jpa.CategoryRepository;
import com.catalog.repository.jpa.OutboxEventRepository;
import com.catalog.repository.jpa.ProductRepository;
import com.catalog.service.impl.ProductServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies product service transactional behavior using mocked repositories.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private OutboxEventRepository outboxRepository;

    @Mock
    private ProductSearchRepository searchRepository;

    private ProductService service;

    /**
     * Creates the service under test with mapper and JSON dependencies.
     */
    @BeforeEach
    void setUp() {
        ProductMapper mapper = Mappers.getMapper(ProductMapper.class);
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        service = new ProductServiceImpl(
                productRepository,
                categoryRepository,
                outboxRepository,
                searchRepository,
                mapper,
                objectMapper);
    }

    /**
     * Ensures product creation persists the product and a matching pending outbox event.
     */
    @Test
    void createPersistsProductAndOutboxEventAtomically() {
        Category category = Category.builder()
                .id(1L)
                .name("Electronics")
                .slug("electronics")
                .build();

        CreateProductRequest request = new CreateProductRequest();
        request.setSku("SKU-1");
        request.setName("Phone");
        request.setPrice(new BigDecimal("199.99"));
        request.setStock(7);
        request.setCategoryId(1L);
        request.setBrand("Acme");

        when(productRepository.existsBySku("SKU-1")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(99L);
            return product;
        });
        when(outboxRepository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = service.create(request);

        assertThat(response.getId()).isEqualTo(99L);
        assertThat(response.getCategorySlug()).isEqualTo("electronics");

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(outboxCaptor.capture());
        OutboxEvent event = outboxCaptor.getValue();

        assertThat(event.getAggregateId()).isEqualTo("99");
        assertThat(event.getEventType()).isEqualTo(ProductEventType.PRODUCT_CREATED);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getPayload()).contains("\"productId\":99");
    }
}
