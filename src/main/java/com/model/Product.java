package com.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record Product(
        UUID id,
        String name,
        UUID categoryId,
        BigDecimal price,
        String sku,
        int quantity,
        UUID merchant,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
