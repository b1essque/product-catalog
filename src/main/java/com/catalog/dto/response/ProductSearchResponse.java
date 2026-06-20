package com.catalog.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Represents product search results and facet aggregations returned by the API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSearchResponse {

    private List<ProductResponse> products;
    private long totalElements;
    private int totalPages;
    private int page;
    private int size;
    private Map<String, Map<String, Long>> facets;
}
