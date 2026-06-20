package com.catalog.service.impl;

import com.catalog.dto.ProductEvent;
import com.catalog.dto.request.CreateProductRequest;
import com.catalog.dto.request.UpdateProductRequest;
import com.catalog.dto.response.PageResponse;
import com.catalog.dto.response.ProductResponse;
import com.catalog.entity.Category;
import com.catalog.entity.OutboxEvent;
import com.catalog.entity.Product;
import com.catalog.enums.OutboxStatus;
import com.catalog.enums.ProductEventType;
import com.catalog.enums.ProductStatus;
import com.catalog.exception.DuplicateSkuException;
import com.catalog.exception.InsufficientStockException;
import com.catalog.exception.ResourceNotFoundException;
import com.catalog.mapper.ProductMapper;
import com.catalog.repository.elastic.ProductSearchRepository;
import com.catalog.repository.jpa.CategoryRepository;
import com.catalog.repository.jpa.OutboxEventRepository;
import com.catalog.repository.jpa.ProductRepository;
import com.catalog.service.ProductService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Implements transactional product management and outbox event creation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final int REINDEX_BATCH_SIZE = 500;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OutboxEventRepository outboxRepository;
    private final ProductSearchRepository searchRepository;
    private final ProductMapper productMapper;
    private final ObjectMapper objectMapper;

    /**
     * Creates a product and persists its outbox event atomically.
     *
     * @param request Product creation payload.
     * @return Created product response.
     */
    @Override
    @Transactional
    @CacheEvict(value = "product-search", allEntries = true)
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateSkuException(request.getSku());
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> ResourceNotFoundException.category(request.getCategoryId()));

        Product product = productMapper.toEntity(request);
        product.setCategory(category);
        Product saved = productRepository.save(product);

        saveOutboxEvent(saved, ProductEventType.PRODUCT_CREATED);
        log.info("Product created: id={}, sku={}", saved.getId(), saved.getSku());
        return productMapper.toResponse(saved);
    }

    /**
     * Retrieves a product by identifier.
     *
     * @param id Product identifier.
     * @return Product response for the requested identifier.
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#id")
    public ProductResponse getById(Long id) {
        return productMapper.toResponse(findById(id));
    }

    /**
     * Retrieves a product by SKU.
     *
     * @param sku Product SKU.
     * @return Product response for the requested SKU.
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'sku:' + #sku")
    public ProductResponse getBySku(String sku) {
        return productMapper.toResponse(productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: sku=" + sku)));
    }

    /**
     * Retrieves a paginated product list for a category.
     *
     * @param categoryId Category identifier.
     * @param page Zero-based page number.
     * @param size Page size.
     * @return Paginated product response.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getByCategory(Long categoryId, int page, int size) {
        categoryRepository.findById(categoryId)
                .orElseThrow(() -> ResourceNotFoundException.category(categoryId));

        Page<Product> productPage = productRepository.findByCategoryId(
                categoryId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        return PageResponse.<ProductResponse>builder()
                .content(productPage.getContent().stream().map(productMapper::toResponse).toList())
                .totalElements(productPage.getTotalElements())
                .totalPages(productPage.getTotalPages())
                .page(productPage.getNumber())
                .size(productPage.getSize())
                .first(productPage.isFirst())
                .last(productPage.isLast())
                .build();
    }

    /**
     * Applies a partial product update and emits relevant outbox events.
     *
     * @param id Product identifier.
     * @param request Product update payload.
     * @return Updated product response.
     */
    @Override
    @Transactional
    @CacheEvict(value = {"products", "product-search"}, allEntries = true)
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = findById(id);

        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getBrand() != null) {
            product.setBrand(request.getBrand());
        }
        if (request.getAttributes() != null) {
            product.setAttributes(request.getAttributes());
        }
        if (request.getImageUrls() != null) {
            product.setImageUrls(request.getImageUrls());
        }
        if (request.getTags() != null) {
            product.setTags(request.getTags());
        }
        if (request.getStock() != null) {
            product.setStock(request.getStock());
        }
        if (request.getOriginalPrice() != null) {
            product.setOriginalPrice(request.getOriginalPrice());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
            saveOutboxEvent(product, ProductEventType.PRICE_CHANGED);
        }
        if (request.getCategoryId() != null && !request.getCategoryId().equals(product.getCategory().getId())) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> ResourceNotFoundException.category(request.getCategoryId()));
            product.setCategory(category);
        }

        Product saved = productRepository.save(product);
        saveOutboxEvent(saved, ProductEventType.PRODUCT_UPDATED);
        log.info("Product updated: id={}", saved.getId());
        return productMapper.toResponse(saved);
    }

    /**
     * Deletes a product and writes a deletion event for the search index.
     *
     * @param id Product identifier.
     */
    @Override
    @Transactional
    @CacheEvict(value = {"products", "product-search"}, allEntries = true)
    public void delete(Long id) {
        Product product = findById(id);
        productRepository.delete(product);
        saveOutboxEvent(product, ProductEventType.PRODUCT_DELETED);
        log.info("Product deleted: id={}", id);
    }

    /**
     * Updates product status and emits an update event.
     *
     * @param id Product identifier.
     * @param status New product status.
     */
    @Override
    @Transactional
    @CacheEvict(value = {"products", "product-search"}, allEntries = true)
    public void updateStatus(Long id, ProductStatus status) {
        Product product = findById(id);
        product.setStatus(status);
        productRepository.save(product);
        saveOutboxEvent(product, ProductEventType.PRODUCT_UPDATED);
    }

    /**
     * Decrements product stock atomically and emits a stock change event.
     *
     * @param id Product identifier.
     * @param quantity Positive quantity to subtract.
     * @throws InsufficientStockException When available stock is lower than requested quantity.
     */
    @Override
    @Transactional
    @CacheEvict(value = {"products", "product-search"}, allEntries = true)
    public void decrementStock(Long id, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        int updated = productRepository.decrementStock(id, quantity);
        if (updated == 0) {
            Product product = findById(id);
            throw new InsufficientStockException(id, quantity, product.getStock());
        }
        productRepository.incrementSoldCount(id, quantity);

        Product product = findById(id);
        saveOutboxEvent(product, ProductEventType.STOCK_CHANGED);
    }

    /**
     * Rebuilds the Elasticsearch index from PostgreSQL products in batches.
     */
    @Override
    @Async
    @Transactional(readOnly = true)
    public void reindexAll() {
        log.info("Starting full product reindex");
        int page = 0;
        long total = 0;
        Page<Product> batch;

        do {
            batch = productRepository.findAll(PageRequest.of(page++, REINDEX_BATCH_SIZE));
            var documents = batch.getContent().stream().map(productMapper::toDocument).toList();
            searchRepository.saveAll(documents);
            total += documents.size();
        } while (!batch.isLast());

        log.info("Full product reindex completed: {} documents", total);
    }

    private Product findById(Long id) {
        return productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> ResourceNotFoundException.product(id));
    }

    private void saveOutboxEvent(Product product, ProductEventType eventType) {
        try {
            ProductEvent event = productMapper.toEvent(product);
            event.setEventId(UUID.randomUUID().toString());
            event.setEventType(eventType);
            event.setOccurredAt(LocalDateTime.now());

            outboxRepository.save(OutboxEvent.builder()
                    .aggregateId(String.valueOf(product.getId()))
                    .eventType(eventType)
                    .payload(objectMapper.writeValueAsString(event))
                    .status(OutboxStatus.PENDING)
                    .build());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event", e);
        }
    }
}
