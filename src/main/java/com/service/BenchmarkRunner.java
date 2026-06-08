package com.service;

import com.repository.GraphRepository;
import com.repository.ProductAttributeRepository;
import com.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.UUID;

public class BenchmarkRunner {

    private final ProductRepository productRepository =
            new ProductRepository();
    private final ProductAttributeRepository attributeRepository =
            new ProductAttributeRepository();
    private final GraphRepository graphRepository = new GraphRepository();

    public static void main(String[] args) {
        BenchmarkRunner benchmarkRunner = new BenchmarkRunner();
        benchmarkRunner.run();
    }

    public void run() {
        warmup();
        benchmarkRelational();
        benchmarkDocument();
        benchmarkGraph();
    }

    private void warmup() {
        System.out.println("Warming up JVM...");
        productRepository.findByCategoryAndMaxPrice("LAPTOP",
                BigDecimal.valueOf(900000));
        System.out.println("Warmup done.\n");
    }

    private void benchmarkRelational() {
        System.out.println("\n=== RELATIONAL BENCHMARK ===");
        long t1 = time(() -> productRepository.findByCategoryAndMaxPrice(
                "LAPTOP", BigDecimal.valueOf(900000)));
        long t2 = time(() -> productRepository.findByCategoryAndMaxPrice(
                "LAPTOP", BigDecimal.valueOf(900000)));
        long t3 = time(() -> productRepository.findByCategoryAndMaxPrice(
                "LAPTOP", BigDecimal.valueOf(900000)));

        System.out.println("Run 1: " + t1 + "ms");
        System.out.println("Run 2: " + t2 + "ms");
        System.out.println("Run 3: " + t3 + "ms");
        System.out.println("Average: " + (t1 + t2 + t3) / 3 + "ms");
    }

    private void benchmarkDocument() {
        System.out.println("\n=== DOCUMENT BENCHMARK ===");
        UUID productId =
                UUID.fromString("fcbc93a0-4912-41cc-b918-ab7eb89aad44");

        long t1 =
                time(() -> attributeRepository.findByProductId(productId));
        long t2 =
                time(() -> attributeRepository.findByProductId(productId));
        long t3 =
                time(() -> attributeRepository.findByProductId(productId));

        System.out.println("Run 1: " + t1 + "ms");
        System.out.println("Run 2: " + t2 + "ms");
        System.out.println("Run 3: " + t3 + "ms");
        System.out.println("Average: " + (t1 + t2 + t3) / 3 + "ms");
    }

    private void benchmarkGraph() {
        System.out.println("\n=== GRAPH BENCHMARK ===");
        UUID startId =
                UUID.fromString("fcbc93a0-4912-41cc-b918-ab7eb89aad44");

        for (int depth = 1; depth <= 3; depth++) {
            final int d = depth;
            long t =
                    time(() -> graphRepository.findRelatedProducts(startId,
                            d));
            System.out.println("Depth " + depth + ": " + t + "ms");
        }
    }

    private long time(Runnable operation) {
        long start = System.currentTimeMillis();
        operation.run();
        return System.currentTimeMillis() - start;
    }
}
