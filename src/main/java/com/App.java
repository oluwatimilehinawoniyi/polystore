package com;

import com.model.Category;
import com.repository.*;
import com.seeder.DataSeeder;
import com.service.BenchmarkRunner;

import java.util.*;

public class App {
    public static void main(String[] args) {
        System.out.println("PolyStore: Multi-Model Data Engine\n");

        // Phase 1: seed the system
        DataSeeder seeder = new DataSeeder();
        List<Category> categories = seeder.seedCategories();
        seeder.seedProducts(categories);

        // Phase 2: run benchmarks
        BenchmarkRunner benchmark = new BenchmarkRunner();
        benchmark.run();
    }
}