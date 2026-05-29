package com.model;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record ProductVariant(
        UUID id,
        UUID product_id,
        Map<String, Object> attributes,
        BigDecimal price,
        int quantity
) {
}