package com.repository;

import com.db.DBConnection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.model.Category;
import com.model.Product;
import com.model.ProductAttribute;
import com.service.SchemaValidator;
import org.postgresql.util.PGobject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProductAttributeRepository {

    private static final ObjectMapper mapper = new ObjectMapper();

    public void save(
            Product product,
            Category category,
            Map<String, Object> attributes) {
        SchemaValidator.validator(category, attributes);

        String query = """
                INSERT INTO product_attributes
                (id, product_id, attributes)
                VALUES (?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement =
                     con.prepareStatement(query)) {
            String schemaJson = mapper.writeValueAsString(attributes);
            PGobject pgObject = new PGobject();
            pgObject.setType("jsonb");
            pgObject.setValue(schemaJson);

            preparedStatement.setObject(1, UUID.randomUUID());
            preparedStatement.setObject(2, product.id());
            preparedStatement.setObject(3, pgObject);

            int rowsAffected = preparedStatement.executeUpdate();

            System.out.println("PRODUCT ATTRIBUTE: Inserted rows " +
                    "affected: " + rowsAffected + " rows.");

        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public List<ProductAttribute> findByProductId(UUID productId) {
        List<ProductAttribute> productAttributes = new ArrayList<>();
        String query = """
                SELECT * FROM product_attributes WHERE product_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, productId);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                PGobject pgObject =
                        (PGobject) resultSet.getObject("attributes");
                Map<String, Object> attributes =
                        mapper.readValue(pgObject.getValue(),
                                new TypeReference<Map<String, Object>>() {
                                });
                productAttributes.add(new ProductAttribute(
                        (UUID) resultSet.getObject("id"),
                        (UUID) resultSet.getObject("product_id"),
                        attributes
                ));

                System.out.println(
                        "Attributes " + resultSet.getObject(
                                "attributes") + " found for product with id " + productId);
            }
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
        return productAttributes;
    }

    public void delete(UUID id) {
        String query = "Delete FROM product_attributes WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, id);
            int rowsDeleted = preparedStatement.executeUpdate();

            if (rowsDeleted > 0) {
                System.out.println(
                        "Deleted " + rowsDeleted + " rows in Product " +
                                "Attributes" +
                                " table");
            } else {
                System.out.println("No product attribute with id " + id +
                        " found");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
