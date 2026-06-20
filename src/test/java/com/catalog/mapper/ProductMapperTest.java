package com.catalog.mapper;

import com.catalog.dto.response.ProductResponse;
import com.catalog.entity.Category;
import com.catalog.entity.Product;
import com.catalog.entity.ProductDocument;
import com.catalog.enums.ProductStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies product mapper behavior for entity and Elasticsearch document mappings.
 */
class ProductMapperTest {

    private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

    /**
     * Ensures product entity mapping includes category fields and computed commerce flags.
     */
    @Test
    void mapsEntityToResponseWithComputedFlags() {
        Category category = Category.builder()
                .id(10L)
                .name("Smartphones")
                .slug("smartphones")
                .build();

        Product product = Product.builder()
                .id(42L)
                .sku("PHONE-1")
                .name("Phone")
                .price(new BigDecimal("80.00"))
                .originalPrice(new BigDecimal("100.00"))
                .stock(5)
                .status(ProductStatus.ACTIVE)
                .category(category)
                .brand("Acme")
                .tags(List.of("android", "camera"))
                .build();

        ProductResponse response = mapper.toResponse(product);

        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getCategorySlug()).isEqualTo("smartphones");
        assertThat(response.isInStock()).isTrue();
        assertThat(response.isDiscounted()).isTrue();
        assertThat(response.getDiscountPercent()).isEqualTo(20);
    }

    /**
     * Ensures product document mapping includes computed discount information.
     */
    @Test
    void mapsDocumentToResponseWithDiscount() {
        ProductDocument document = ProductDocument.builder()
                .id("42")
                .name("Phone")
                .price(new BigDecimal("75.00"))
                .originalPrice(new BigDecimal("100.00"))
                .discounted(true)
                .inStock(true)
                .build();

        ProductResponse response = mapper.documentToResponse(document);

        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getDiscountPercent()).isEqualTo(25);
        assertThat(response.isInStock()).isTrue();
    }
}
