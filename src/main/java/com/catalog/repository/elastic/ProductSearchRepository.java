package com.catalog.repository.elastic;

import com.catalog.entity.ProductDocument;
import com.catalog.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

/**
 * Provides Spring Data Elasticsearch access to product search documents.
 */
@Repository
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {

    /**
     * Finds product documents by status.
     *
     * @param status Product status filter.
     * @param pageable Page request.
     * @return Page of matching product documents.
     */
    Page<ProductDocument> findByStatus(ProductStatus status, Pageable pageable);

    /**
     * Finds product documents by category slug and status.
     *
     * @param categorySlug Category slug filter.
     * @param status Product status filter.
     * @param pageable Page request.
     * @return Page of matching product documents.
     */
    Page<ProductDocument> findByCategorySlugAndStatus(String categorySlug, ProductStatus status, Pageable pageable);

    /**
     * Finds product documents by brand and status.
     *
     * @param brand Brand filter.
     * @param status Product status filter.
     * @param pageable Page request.
     * @return Page of matching product documents.
     */
    Page<ProductDocument> findByBrandAndStatus(String brand, ProductStatus status, Pageable pageable);

    /**
     * Finds product documents containing a tag with a specific status.
     *
     * @param tag Tag filter.
     * @param status Product status filter.
     * @param pageable Page request.
     * @return Page of matching product documents.
     */
    Page<ProductDocument> findByTagsContainingAndStatus(String tag, ProductStatus status, Pageable pageable);

    /**
     * Runs a full-text multi-match search over searchable product fields.
     *
     * @param query User search query.
     * @param pageable Page request.
     * @return Page of matching product documents.
     */
    @Query("""
            {
              "multi_match": {
                "query": "?0",
                "fields": ["name^3", "name.autocomplete^2", "description", "brand^2", "tags"],
                "type": "best_fields",
                "fuzziness": "AUTO"
              }
            }
            """)
    Page<ProductDocument> fullTextSearch(String query, Pageable pageable);
}
