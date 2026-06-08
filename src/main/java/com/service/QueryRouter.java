package com.service;

import com.model.QueryIntent;
import com.repository.GraphRepository;
import com.repository.ProductAttributeRepository;
import com.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public class QueryRouter {
    private final ProductRepository productRepository;
    private final ProductAttributeRepository attributeRepository;
    private final GraphRepository graphRepository;

    public QueryRouter(
            ProductRepository productRepository,
            ProductAttributeRepository attributeRepository,
            GraphRepository graphRepository) {
        this.productRepository = productRepository;
        this.attributeRepository = attributeRepository;
        this.graphRepository = graphRepository;
    }

    public Object route(QueryIntent intent, Map<String, Object> params) {

        return switch (intent) {
            case FILTER_BY_CATEGORY_AND_PRICE ->
                    productRepository.findByCategoryAndMaxPrice(
                            (String) params.get("categoryName"),
                            (BigDecimal) params.get("maxPrice")
                    );
            case GET_PRODUCT_ATTRIBUTES ->
                    attributeRepository.findByProductId(
                            (UUID) params.get("productId"));
            case GET_RELATED_PRODUCTS ->
                    graphRepository.findRelatedProducts(
                            (UUID) params.get("productId"),
                            (int) params.get("maxDepth")
                    );
        };
    }
}