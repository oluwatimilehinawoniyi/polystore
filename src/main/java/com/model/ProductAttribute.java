package com.model;

import java.util.Map;
import java.util.UUID;

public record ProductAttribute(
        UUID id,
        UUID productId,
        Map<String, Object> attributes
) {
}
