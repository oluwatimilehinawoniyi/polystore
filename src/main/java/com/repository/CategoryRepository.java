package com.repository;

import com.db.DBConnection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.model.Category;
import org.postgresql.util.PGobject;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CategoryRepository {

    private static final ObjectMapper mapper = new ObjectMapper();

    public void save(Category category) {
        String query =
                "INSERT INTO categories (id, name, required_schema) " +
                        "VALUES " +
                        "(?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(
                     query)) {
            String schemaJson = mapper.writeValueAsString(
                    category.requiredSchema());

            PGobject jsonObject = new PGobject();
            jsonObject.setType("jsonb");
            jsonObject.setValue(schemaJson);

            preparedStatement.setObject(1, category.id());
            preparedStatement.setString(2, category.name());
            preparedStatement.setObject(3, jsonObject);

            int rowsInserted = preparedStatement.executeUpdate();

            System.out.println(
                    "Inserted " + rowsInserted + " rows into the " +
                            "categories");
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public Category findById(UUID id) {
        String query = "SELECT * FROM categories WHERE id = ?";
        Category category = null;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, id);
            ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                PGobject jsonObject =
                        (PGobject) resultSet.getObject("required_schema");
                Map<String, String> requiredSchema =
                        mapper.readValue(
                                jsonObject.getValue(),
                                new TypeReference<Map<String, String>>() {
                                }
                        );
                category = new Category(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        requiredSchema
                );

                System.out.println(resultSet.getString("name") + " " +
                        "category found " +
                        "with id: " + id);
            } else {
                System.out.println("No category found with id: " + id);
            }
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
        return category;
    }

    public List<Category> findAll() {
        String query = "SELECT id, name, required_schema FROM categories";
        List<Category> categories = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement();) {
            ResultSet resultSet = statement.executeQuery(query);
            while (resultSet.next()) {
                PGobject pGobject =
                        (PGobject) resultSet.getObject("required_schema");
                Map<String, String> requiredSchema =
                        mapper.readValue(pGobject.getValue(),
                                new TypeReference<Map<String, String>>() {
                                }
                        );

                categories.add(new Category(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        requiredSchema
                ));
            }
            System.out.println(categories.size() + " categories found");
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
        return categories;
    }

    public void update(Category category) {
        String query = "UPDATE categories SET id = ?, name = ?, " +
                "required_schema = ? WHERE id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement preparedStatement =
                     connection.prepareStatement(query)
        ) {
            String schemaJson = mapper.writeValueAsString(
                    category.requiredSchema());

            PGobject jsonObject = new PGobject();
            jsonObject.setType("jsonb");
            jsonObject.setValue(schemaJson);

            preparedStatement.setObject(1, category.id());
            preparedStatement.setString(2, category.name());
            preparedStatement.setObject(3, jsonObject);
            preparedStatement.setObject(4, category.id());

            int rowUpdated = preparedStatement.executeUpdate();

            System.out.println("Updated " + rowUpdated + " rows updated");
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public void delete(UUID id) {
        String query = "DELETE FROM categories WHERE id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(
                     query)
        ) {
            preparedStatement.setObject(1, id);
            int rowsDeleted = preparedStatement.executeUpdate();
            if (rowsDeleted == 0) {
                System.out.println("No category found with id: " + id);
            } else {
                System.out.println(
                        rowsDeleted + " rows deleted from the categories");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
