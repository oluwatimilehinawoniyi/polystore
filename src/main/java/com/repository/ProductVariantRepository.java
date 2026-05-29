package com.repository;

import com.db.DBConnection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.model.ProductVariant;
import org.postgresql.util.PGobject;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProductVariantRepository {

    private static final ObjectMapper mapper = new ObjectMapper();

    public void save(
            UUID productId,
            Map<String, Object> variantAttributes,
            BigDecimal price,
            int quantity) {
        String query = """
                INSERT INTO product_variants
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement =
                     con.prepareStatement(query)) {
            String attributes =
                    mapper.writeValueAsString(variantAttributes);
            PGobject jsonObject = new PGobject();
            jsonObject.setType("jsonb");
            jsonObject.setValue(attributes);

            preparedStatement.setObject(1, UUID.randomUUID());
            preparedStatement.setObject(2, productId);
            preparedStatement.setObject(3, jsonObject);
            preparedStatement.setBigDecimal(4, price);
            preparedStatement.setInt(5, quantity);

            int affected = preparedStatement.executeUpdate();

            System.out.println(
                    "PRODUCT VARIANT ADDED: " + affected + " record(s) affected.");
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public List<ProductVariant> findById(UUID productId) {
        List<ProductVariant> productVariants = new ArrayList<>();
        String query = """
                SELECT * FROM product_variants WHERE product_id = ?;
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, productId);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                PGobject jsonObject = (PGobject) resultSet.getObject(
                        "attributes");
                Map<String, Object> attributes = mapper.readValue(
                        jsonObject.getValue(),
                        new TypeReference<Map<String, Object>>() {
                        }
                );

                productVariants.add(new ProductVariant(
                        (UUID) resultSet.getObject("id"),
                        (UUID) resultSet.getObject("product_id"),
                        attributes,
                        resultSet.getBigDecimal("price"),
                        resultSet.getInt("quantity")
                ));

                System.out.println(
                        "PRODUCT VARIANT: Variants " + attributes + " found for Product with id " + productId);
            }
        } catch (SQLException | JsonProcessingException e) {
            e.printStackTrace();
        }

        return productVariants;
    }
}
