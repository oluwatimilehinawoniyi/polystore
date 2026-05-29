package com.repository;

import com.db.DBConnection;
import com.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class GraphRepository {
    private ProductRepository productRepository = new ProductRepository();

    public void addRelationship(UUID source, UUID target,
                                String relationship, int weight) {
        String query = """
                INSERT INTO product_relationships
                (source, target, relationship, weight)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement =
                     con.prepareStatement(query)) {
            preparedStatement.setObject(1, source);
            preparedStatement.setObject(2, target);
            preparedStatement.setString(3, relationship);
            preparedStatement.setInt(4, weight);

            int rowAffected = preparedStatement.executeUpdate();
            System.out.println(
                    "PRODUCT RELATIONSHIP: " + rowAffected + " rows inserted.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Product> findRelatedProducts(UUID startProductId, int maxDepth) {
        Queue<Map.Entry<UUID, Integer>> queue = new LinkedList<>();
        Set<UUID> visited = new HashSet<>();
        List<Product> products = new ArrayList<>();

        queue.offer(Map.entry(startProductId, 0));
        visited.add(startProductId);

        while (!queue.isEmpty()) {
            var current = queue.poll();
            UUID nodeId = current.getKey();
            int currentDepth = current.getValue();

            if (currentDepth < maxDepth) {
                for (UUID neighbour : getNeighbours(nodeId)) {
                    if (!visited.contains(neighbour)) {
                        queue.offer(
                                Map.entry(neighbour, currentDepth + 1));
                        visited.add(neighbour);
                    }
                }
            }
        }

        for (UUID productId : visited) {
            if (!productId.equals(startProductId)) {
                products.add(productRepository.findById(productId));
            }
        }

        return products;
    }

    private List<UUID> getNeighbours(UUID productId) {
        String query = """
                SELECT target FROM product_relationships
                where source = ?
                """;
        List<UUID> neigbours = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, productId);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                neigbours.add((UUID) resultSet.getObject("target"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return neigbours;
    }
}
