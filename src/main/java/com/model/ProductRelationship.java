package com.model;

import java.util.UUID;

public record ProductRelationship(
        UUID source,
        UUID target,
        String relationship,
        int weight
) {
}

