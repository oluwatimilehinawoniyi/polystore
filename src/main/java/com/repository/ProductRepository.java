package com.repository;

import com.db.DBConnection;
import com.model.Product;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class ProductRepository {

    public void save(Product product) {
        String query =
                """
                        INSERT INTO Products
                        (id, name, category_id, price, sku,
                        quantity, merchant, created_at, updated_at)
                        VALUES
                        (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement =
                     con.prepareStatement(query)) {

            preparedStatement.setObject(1, product.id());
            preparedStatement.setString(2, product.name());
            preparedStatement.setObject(3, product.categoryId());
            preparedStatement.setBigDecimal(4, product.price());
            preparedStatement.setString(5, product.sku());
            preparedStatement.setInt(6, product.quantity());
            preparedStatement.setObject(7, product.merchant());
            preparedStatement.setObject(8, product.createdAt());
            preparedStatement.setObject(9, product.updatedAt());

            int rowsInserted = preparedStatement.executeUpdate();

            System.out.println(
                    "Inserted " + rowsInserted + " rows into Products table");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Product findById(UUID id) {
        String query = "SELECT * FROM products WHERE id = ?";
        Product product = null;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, id);
            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                product = new Product(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        (UUID) resultSet.getObject("category_id"),
                        resultSet.getBigDecimal("price"),
                        resultSet.getString("sku"),
                        resultSet.getInt("quantity"),
                        (UUID) resultSet.getObject("merchant"),
                        resultSet.getTimestamp("created_at")
                                .toLocalDateTime(),
                        resultSet.getTimestamp("updated_at")
                                .toLocalDateTime()
                );
            } else {
                System.out.println("No product with id " + id + " found");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return product;
    }

    public List<Product> findAll() {
        String query = "SELECT * FROM products";
        List<Product> products = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                products.add(new Product(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        (UUID) resultSet.getObject("category_id"),
                        resultSet.getBigDecimal("price"),
                        resultSet.getString("sku"),
                        resultSet.getInt("quantity"),
                        (UUID) resultSet.getObject("merchant"),
                        resultSet.getTimestamp("created_at")
                                .toLocalDateTime(),
                        resultSet.getTimestamp("updated_at")
                                .toLocalDateTime()
                ));
            }
            System.out.println("Found " + products.size() + " products");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    public void update(Product product) {
        String query = """
                UPDATE products
                SET id = ?,
                name = ?,
                category_id = ?,
                price = ?,
                sku = ?,
                quantity = ?,
                merchant = ?,
                created_at = ?,
                updated_at = ?
                WHERE id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, product.id());
            preparedStatement.setString(2, product.name());
            preparedStatement.setObject(3, product.categoryId());
            preparedStatement.setBigDecimal(4, product.price());
            preparedStatement.setString(5, product.sku());
            preparedStatement.setInt(6, product.quantity());
            preparedStatement.setObject(7, product.merchant());
            preparedStatement.setObject(8, product.createdAt());
            preparedStatement.setObject(9, product.updatedAt());
            preparedStatement.setObject(10, product.id());

            int rowsUpdated = preparedStatement.executeUpdate();
            System.out.println(
                    "Updated " + rowsUpdated + " rows into Products table");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void delete(UUID id) {
        String query = "Delete FROM products WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setObject(1, id);
            int rowsDeleted = preparedStatement.executeUpdate();

            if (rowsDeleted > 0) {
                System.out.println(
                        "Deleted " + rowsDeleted + " rows into Products table");
            } else {
                System.out.println("No product with id " + id + " found");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Product> findByCategoryAndMaxPrice(
            String categoryName,
            BigDecimal maxPrice) {
        String query = """
                SELECT products.* FROM products
                JOIN categories ON
                products.category_id = categories.id
                WHERE categories.name = ? 
                AND products.price < ?
                """;
        List<Product> products = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement preparedStatement = con.prepareStatement(
                     query)) {
            preparedStatement.setString(1, categoryName);
            preparedStatement.setBigDecimal(2, maxPrice);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                products.add(new Product(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        (UUID) resultSet.getObject("category_id"),
                        resultSet.getBigDecimal("price"),
                        resultSet.getString("sku"),
                        resultSet.getInt("quantity"),
                        (UUID) resultSet.getObject("merchant"),
                        resultSet.getTimestamp("created_at")
                                .toLocalDateTime(),
                        resultSet.getTimestamp("updated_at")
                                .toLocalDateTime()
                ));
            }
            System.out.println("Found " + products.size() + " products");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    public List<Product> findByIds(Set<UUID> ids) {
        if (ids.isEmpty()) return new ArrayList<>();

        String placeholders = ids.stream()
                .map(id -> "?")
                .collect(Collectors.joining(", "));

        String query =
                "SELECT * FROM products WHERE id IN (" + placeholders + ")";
        List<Product> products = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            int index = 1;
            for (UUID id : ids) {
                ps.setObject(index++, id);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                products.add(new Product(
                        (UUID) rs.getObject("id"),
                        rs.getString("name"),
                        (UUID) rs.getObject("category_id"),
                        rs.getBigDecimal("price"),
                        rs.getString("sku"),
                        rs.getInt("quantity"),
                        (UUID) rs.getObject("merchant"),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        rs.getTimestamp("updated_at").toLocalDateTime()
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }
}

