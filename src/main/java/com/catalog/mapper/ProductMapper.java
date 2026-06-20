package com.catalog.mapper;

import com.catalog.dto.ProductEvent;
import com.catalog.dto.request.CreateProductRequest;
import com.catalog.dto.response.ProductResponse;
import com.catalog.entity.Product;
import com.catalog.entity.ProductDocument;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Maps product entities, Elasticsearch documents, API responses, and outbox event payloads.
 */
@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ProductMapper {

    /**
     * Maps a PostgreSQL product entity to an API response.
     *
     * @param product Product entity with category data.
     * @return Product response DTO.
     */
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "inStock", expression = "java(product.isInStock())")
    @Mapping(target = "discounted", expression = "java(product.isDiscounted())")
    @Mapping(target = "discountPercent", expression = "java(calcDiscountPercent(product))")
    ProductResponse toResponse(Product product);

    /**
     * Maps a product creation request to a new PostgreSQL entity.
     *
     * @param request Product creation payload.
     * @return Product entity ready for category assignment and persistence.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "averageRating", constant = "0")
    @Mapping(target = "reviewCount", constant = "0")
    @Mapping(target = "soldCount", constant = "0")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(CreateProductRequest request);

    /**
     * Maps a PostgreSQL product entity to an Elasticsearch document.
     *
     * @param product Product entity with category data.
     * @return Elasticsearch product document.
     */
    @Mapping(target = "id", expression = "java(String.valueOf(product.getId()))")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "inStock", expression = "java(product.isInStock())")
    @Mapping(target = "discounted", expression = "java(product.isDiscounted())")
    ProductDocument toDocument(Product product);

    /**
     * Maps an Elasticsearch product document to an API response.
     *
     * @param doc Elasticsearch product document.
     * @return Product response DTO.
     */
    @Mapping(target = "id", expression = "java(Long.parseLong(doc.getId()))")
    @Mapping(target = "discountPercent", expression = "java(calcDocDiscountPercent(doc))")
    ProductResponse documentToResponse(ProductDocument doc);

    /**
     * Maps a PostgreSQL product entity to an outbox event payload.
     *
     * @param product Product entity with category data.
     * @return Product event payload without transport metadata.
     */
    @Mapping(target = "productId", source = "id")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "eventId", ignore = true)
    @Mapping(target = "eventType", ignore = true)
    @Mapping(target = "occurredAt", ignore = true)
    ProductEvent toEvent(Product product);

    /**
     * Calculates discount percent for a persisted product entity.
     *
     * @param product Product entity containing current and original prices.
     * @return Rounded discount percent, or null when the product is not discounted.
     */
    default Integer calcDiscountPercent(Product product) {
        if (product.getOriginalPrice() == null || product.getOriginalPrice().compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        if (!product.isDiscounted()) {
            return null;
        }
        return product.getOriginalPrice().subtract(product.getPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(product.getOriginalPrice(), 0, RoundingMode.HALF_UP)
                .intValue();
    }

    /**
     * Calculates discount percent for an Elasticsearch product document.
     *
     * @param doc Product document containing current and original prices.
     * @return Rounded discount percent, or null when the document is not discounted.
     */
    default Integer calcDocDiscountPercent(ProductDocument doc) {
        if (doc.getOriginalPrice() == null || doc.getOriginalPrice().compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        if (!doc.isDiscounted()) {
            return null;
        }
        return doc.getOriginalPrice().subtract(doc.getPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(doc.getOriginalPrice(), 0, RoundingMode.HALF_UP)
                .intValue();
    }
}
