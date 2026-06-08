package com.repository;

import com.db.DBConnection;
import com.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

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

    public List<Product> findRelatedProducts(UUID startProductId,
                                             int maxDepth) {
        Set<UUID> visited = new HashSet<>();
        visited.add(startProductId);

        Set<UUID> currentLevel = new HashSet<>();
        currentLevel.add(startProductId);

        for (int depth = 0; depth < maxDepth; depth++) {
            // fetch all neighbours for entire current level in one query
            Map<UUID, List<UUID>> neighbourMap =
                    getNeighboursBatch(currentLevel);

            Set<UUID> nextLevel = new HashSet<>();
            for (List<UUID> neighbours : neighbourMap.values()) {
                for (UUID neighbour : neighbours) {
                    if (!visited.contains(neighbour)) {
                        visited.add(neighbour);
                        nextLevel.add(neighbour);
                    }
                }
            }

            if (nextLevel.isEmpty()) break; // graph exhausted
            currentLevel = nextLevel;
        }

        // batch fetch all results
        Set<UUID> relatedIds = visited.stream()
                .filter(id -> !id.equals(startProductId))
                .collect(Collectors.toSet());

        return productRepository.findByIds(relatedIds);
    }

    private Map<UUID, List<UUID>> getNeighboursBatch(Set<UUID> nodeIds) {
        if (nodeIds.isEmpty()) return new HashMap<>();

        String placeholders = nodeIds.stream()
                .map(id -> "?")
                .collect(Collectors.joining(", "));

        String query =
                "SELECT source, target FROM product_relationships " +
                        "WHERE source IN (" + placeholders + ")";

        Map<UUID, List<UUID>> neighbourMap = new HashMap<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            int index = 1;
            for (UUID id : nodeIds) {
                ps.setObject(index++, id);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                UUID source = (UUID) rs.getObject("source");
                UUID target = (UUID) rs.getObject("target");
                neighbourMap.computeIfAbsent(source,
                        k -> new ArrayList<>()).add(target);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return neighbourMap;
    }
}
