package com.model;

import java.util.Map;
import java.util.UUID;

public record Category(
        UUID id,
        String name,
        Map<String, String> requiredSchema
) {
}
