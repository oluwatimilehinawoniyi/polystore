package com.service;

import com.exception.SchemaMismatchException;
import com.model.Category;

import java.util.Map;

public class SchemaValidator {
    public static void validator(
            Category category,
            Map<String, Object> incomingAttributes) {
        for (String key : category.requiredSchema().keySet()) {
            if (!incomingAttributes.containsKey(key)) {
                throw new SchemaMismatchException(
                        "Missing required field " +
                                "for " + category.name() + ": " + key);
            }
        }
        System.out.println(
                "Schema validated correctly for " + category.name() + " " +
                        "against " + incomingAttributes);
    }
}
