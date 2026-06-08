package com.service;

import com.model.Category;
import com.model.Product;
import com.repository.CategoryRepository;
import com.repository.ProductAttributeRepository;
import com.repository.ProductRepository;

import java.util.Map;

public class TransactionCoordinator {

    ProductRepository productRepository = new ProductRepository();
    CategoryRepository categoryRepository = new CategoryRepository();
    ProductAttributeRepository productAttributeRepository =
            new ProductAttributeRepository();

    public void coordinate(
            Product product,
            Category category,
            Map<String, Object> attributes
    ) {
        try {
            productRepository.save(product);
        } catch (Exception e) {
            System.out.println("Step 1 failed: nothing to compensate");
            throw new RuntimeException(
                    "Product creation failed at relational layer", e);
        }

        try {
            productAttributeRepository.save(product, category, attributes);
        } catch (Exception e) {
            System.out.println("Step 2 failed: compensating step 1");
            productRepository.delete(product.id());
            throw new RuntimeException(
                    "Product creation failed at document layer", e);
        }

        try {
            System.out.println("Step 3: product registered in graph " +
                    "layer");
        } catch (Exception e) {
            System.out.println("Step 3 failed: compensating step 1 and 2");
            productAttributeRepository.delete(product.id());
            productRepository.delete(product.id());
            throw new RuntimeException(
                    "Product creation failed at graph " +
                            "layer", e);
        }
        System.out.println("Product created successfully across all " +
                "three layers: " + product.name());
    }
}
