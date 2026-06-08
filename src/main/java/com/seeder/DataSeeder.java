package com.seeder;

import com.model.Category;
import com.model.Product;
import com.repository.CategoryRepository;
import com.repository.ProductRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class DataSeeder {
    private static int RUN_CATEGORY_SEEDER_ONCE = 0;
    private static int RUN_PRODUCT_SEEDER_ONCE = 0;

    Random random = new Random();

    private final CategoryRepository categoryRepository =
            new CategoryRepository();
    private final ProductRepository productRepository = new ProductRepository();
    // Categories with their required schemas
    Map<String, Map<String, String>> categories = Map.of(
            "LAPTOP",
            Map.of("brand", "string", "ram_gb", "integer", "storage_gb",
                    "integer", "processor", "string"),
            "CLOTHING",
            Map.of("brand", "string", "size", "string", "material",
                    "string", "color", "string"),
            "SMARTPHONE",
            Map.of("brand", "string", "ram_gb", "integer", "storage_gb",
                    "integer", "screen_size", "string"),
            "FOOTWEAR",
            Map.of("brand", "string", "size", "string", "material",
                    "string"),
            "FOOD",
            Map.of("brand", "string", "weight_g", "integer", "ingredients",
                    "string", "expiry_days", "integer"),
            "FURNITURE",
            Map.of("brand", "string", "material", "string", "weight_kg",
                    "integer"),
            "BOOK", Map.of("author", "string", "isbn", "string", "pages",
                    "integer", "genre", "string"),
            "APPLIANCE",
            Map.of("brand", "string", "wattage", "integer", "voltage",
                    "string"),
            "SPORTS",
            Map.of("brand", "string", "material", "string", "weight_kg",
                    "integer"),
            "BEAUTY", Map.of("brand", "string", "volume_ml", "integer",
                    "ingredients", "string")
    );

    // Product names per category
    Map<String, List<String>> productNames = Map.of(
            "LAPTOP",
            List.of("Dell XPS 15", "MacBook Pro M3", "HP Spectre x360",
                    "Lenovo ThinkPad X1", "Asus ROG Zephyrus"),
            "CLOTHING", List.of("Plain White Tee", "Slim Fit Jeans",
                    "Hooded Sweatshirt", "Polo Shirt", "Cargo Shorts"),
            "SMARTPHONE", List.of("iPhone 15 Pro", "Samsung Galaxy S24",
                    "Google Pixel 8", "OnePlus 12", "Tecno Camon 20"),
            "FOOTWEAR", List.of("Nike Air Max", "Adidas Ultraboost",
                    "Timberland Boots", "Converse Chuck Taylor",
                    "Clarks Desert Boot"),
            "FOOD", List.of("Indomie Noodles", "Golden Morn Cereal",
                    "Dangote Sugar 1kg", "Milo 400g",
                    "Honeywell Flour 1kg"),
            "FURNITURE",
            List.of("Office Chair", "Standing Desk", "3-Seater Sofa",
                    "Bookshelf", "Bed Frame"),
            "BOOK", List.of("DDIA by Kleppmann", "Clean Code",
                    "The Pragmatic Programmer", "System Design Interview",
                    "Atomic Habits"),
            "APPLIANCE", List.of("Samsung 2HP AC", "LG Washing Machine",
                    "Thermocool Refrigerator", "Panasonic Microwave",
                    "Philips Air Fryer"),
            "SPORTS", List.of("Jumping Rope", "Yoga Mat", "Dumbbell Set",
                    "Resistance Bands", "Football"),
            "BEAUTY", List.of("Neutrogena Moisturizer", "Vaseline Lotion",
                    "Dove Shampoo", "Nivea Deodorant", "Olay Face Cream")
    );

    public List<Category> seedCategories() {
        List<Category> saved = new ArrayList<>();
        if (RUN_CATEGORY_SEEDER_ONCE == 0) {
            for (String category : categories.keySet()) {
                Category newCategory = new Category(
                        UUID.randomUUID(),
                        category,
                        categories.get(category)
                );
                categoryRepository.save(newCategory);
                saved.add(newCategory);
            }
            RUN_CATEGORY_SEEDER_ONCE++;
        }
        return saved;
    }

    public void seedProducts(List<Category> savedCategories) {
        if (RUN_PRODUCT_SEEDER_ONCE == 0) {
            for (Category category : savedCategories) {
                List<String> names = productNames.get(category.name());
                for (String name : names) {
                    for (int i = 0; i < 200; i++) {
                        int quantity = random.nextInt(150) + 20;
                        Product product = new Product(
                                UUID.randomUUID(),
                                name,
                                category.id(),
                                BigDecimal
                                        .valueOf(random.nextInt(
                                                900000) + 10000),
                                skuGenerator(name, category.name()),
                                quantity,
                                UUID.randomUUID(),
                                LocalDateTime.now(),
                                LocalDateTime.now()
                        );
                        productRepository.save(product);
                    }
                }
            }
            RUN_PRODUCT_SEEDER_ONCE++;
        }
    }

    private String skuGenerator(String productName, String category) {
        return category.substring(0, 3) + "-"
                + productName.replace(" ", "")
                .substring(0, Math.min(6, productName.replace(" ", "").length()))
                .toUpperCase()
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
