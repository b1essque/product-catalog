package com.catalog.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import com.catalog.dto.request.ProductSearchRequest;
import com.catalog.dto.response.ProductResponse;
import com.catalog.dto.response.ProductSearchResponse;
import com.catalog.entity.ProductDocument;
import com.catalog.enums.ProductStatus;
import com.catalog.exception.SearchUnavailableException;
import com.catalog.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Executes Elasticsearch catalog searches, autocomplete queries, and facet aggregation mapping.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSearchService {

    private static final String INDEX = "products";

    private final ElasticsearchClient esClient;
    private final ProductMapper productMapper;

    /**
     * Searches indexed products by full-text query, filters, sorting, pagination, and aggregations.
     *
     * @param request Search criteria from the API layer.
     * @return Search response containing products, totals, and facet buckets.
     * @throws SearchUnavailableException When Elasticsearch cannot serve the query.
     */
    @Cacheable(value = "product-search", key = "#request.toString()", unless = "#result.totalElements == 0")
    public ProductSearchResponse search(ProductSearchRequest request) {
        try {
            SearchResponse<ProductDocument> response = esClient.search(buildSearchRequest(request), ProductDocument.class);

            List<ProductResponse> products = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(Objects::nonNull)
                    .map(productMapper::documentToResponse)
                    .toList();

            long total = response.hits().total() == null ? 0 : response.hits().total().value();
            int totalPages = request.getSize() == 0 ? 0 : (int) Math.ceil((double) total / request.getSize());

            return ProductSearchResponse.builder()
                    .products(products)
                    .totalElements(total)
                    .totalPages(totalPages)
                    .page(request.getPage())
                    .size(request.getSize())
                    .facets(extractFacets(response))
                    .build();
        } catch (Exception e) {
            log.error("Elasticsearch search failed", e);
            throw new SearchUnavailableException(e);
        }
    }

    /**
     * Finds product-name autocomplete suggestions for a prefix.
     *
     * @param prefix Prefix typed by the user.
     * @param size Maximum requested number of suggestions.
     * @return Distinct product name suggestions.
     */
    public List<String> suggest(String prefix, int size) {
        if (prefix == null || prefix.isBlank()) {
            return List.of();
        }
        try {
            SearchResponse<ProductDocument> response = esClient.search(s -> s
                            .index(INDEX)
                            .size(Math.min(Math.max(size, 1), 50))
                            .source(src -> src.filter(f -> f.includes("name")))
                            .query(q -> q.match(m -> m.field("name.autocomplete").query(prefix))),
                    ProductDocument.class);

            return response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(Objects::nonNull)
                    .map(ProductDocument::getName)
                    .distinct()
                    .toList();
        } catch (Exception e) {
            log.warn("Autocomplete suggestion failed: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Builds an Elasticsearch search request from API-level search criteria.
     *
     * @param request Search criteria from the API layer.
     * @return Elasticsearch search request.
     */
    SearchRequest buildSearchRequest(ProductSearchRequest request) {
        List<Query> mustClauses = new ArrayList<>();
        List<Query> filterClauses = new ArrayList<>();

        if (request.getQuery() != null && !request.getQuery().isBlank()) {
            mustClauses.add(Query.of(q -> q.multiMatch(mm -> mm
                    .query(request.getQuery())
                    .fields("name^3", "name.autocomplete^2", "description", "brand^2", "tags")
                    .type(TextQueryType.BestFields)
                    .fuzziness("AUTO"))));
        } else {
            mustClauses.add(Query.of(q -> q.matchAll(m -> m)));
        }

        ProductStatus status = Optional.ofNullable(request.getStatus()).orElse(ProductStatus.ACTIVE);
        filterClauses.add(Query.of(q -> q.term(t -> t.field("status").value(status.name()))));

        if (request.getCategorySlug() != null && !request.getCategorySlug().isBlank()) {
            filterClauses.add(Query.of(q -> q.term(t -> t.field("categorySlug").value(request.getCategorySlug()))));
        }
        if (request.getBrand() != null && !request.getBrand().isBlank()) {
            filterClauses.add(Query.of(q -> q.term(t -> t.field("brand").value(request.getBrand()))));
        }
        if (request.getTags() != null) {
            request.getTags().stream()
                    .filter(tag -> tag != null && !tag.isBlank())
                    .forEach(tag -> filterClauses.add(Query.of(q -> q.term(t -> t.field("tags").value(tag)))));
        }
        if (Boolean.TRUE.equals(request.getInStock())) {
            filterClauses.add(Query.of(q -> q.term(t -> t.field("inStock").value(true))));
        }
        if (Boolean.TRUE.equals(request.getDiscounted())) {
            filterClauses.add(Query.of(q -> q.term(t -> t.field("discounted").value(true))));
        }
        if (request.getMinPrice() != null || request.getMaxPrice() != null) {
            filterClauses.add(Query.of(q -> q.range(r -> {
                var builder = r.field("price");
                if (request.getMinPrice() != null) {
                    builder.gte(JsonData.of(request.getMinPrice()));
                }
                if (request.getMaxPrice() != null) {
                    builder.lte(JsonData.of(request.getMaxPrice()));
                }
                return builder;
            })));
        }
        if (request.getMinRating() != null) {
            filterClauses.add(Query.of(q -> q.range(r -> r
                    .field("averageRating")
                    .gte(JsonData.of(request.getMinRating())))));
        }

        BoolQuery boolQuery = BoolQuery.of(b -> b.must(mustClauses).filter(filterClauses));
        return SearchRequest.of(s -> {
            var search = s.index(INDEX)
                    .from(request.getPage() * request.getSize())
                    .size(request.getSize())
                    .query(q -> q.bool(boolQuery))
                    .aggregations("brands", Aggregation.of(a -> a.terms(t -> t.field("brand").size(50))))
                    .aggregations("categories", Aggregation.of(a -> a.terms(t -> t.field("categoryName").size(50))))
                    .aggregations("tags", Aggregation.of(a -> a.terms(t -> t.field("tags").size(100))));

            switch (Optional.ofNullable(request.getSortBy()).orElse("created_desc")) {
                case "price_asc" -> search.sort(so -> so.field(f -> f.field("price").order(SortOrder.Asc)));
                case "price_desc" -> search.sort(so -> so.field(f -> f.field("price").order(SortOrder.Desc)));
                case "rating_desc" -> search.sort(so -> so.field(f -> f.field("averageRating").order(SortOrder.Desc)));
                case "popular" -> search.sort(so -> so.field(f -> f.field("soldCount").order(SortOrder.Desc)));
                default -> search.sort(so -> so.field(f -> f.field("createdAt").order(SortOrder.Desc)));
            }
            return search;
        });
    }

    private Map<String, Map<String, Long>> extractFacets(SearchResponse<ProductDocument> response) {
        Map<String, Map<String, Long>> facets = new LinkedHashMap<>();
        extractTermsAggregation(response, "brands", facets);
        extractTermsAggregation(response, "categories", facets);
        extractTermsAggregation(response, "tags", facets);
        return facets;
    }

    private void extractTermsAggregation(
            SearchResponse<ProductDocument> response,
            String name,
            Map<String, Map<String, Long>> facets) {
        var aggregation = response.aggregations().get(name);
        if (aggregation == null || !aggregation.isSterms()) {
            return;
        }
        Map<String, Long> buckets = new LinkedHashMap<>();
        aggregation.sterms().buckets().array()
                .forEach(bucket -> buckets.put(bucket.key().stringValue(), bucket.docCount()));
        if (!buckets.isEmpty()) {
            facets.put(name, buckets);
        }
    }
}
