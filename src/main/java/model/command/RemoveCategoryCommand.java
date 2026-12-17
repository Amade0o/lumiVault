package model.command;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Traslada los productos y elimina la categoría en una sola operación.
public class RemoveCategoryCommand extends CatalogCommand {
    
    private final int categoryId;
    private final Integer destinationId;
    
    public RemoveCategoryCommand(int categoryId) {
        this(categoryId, null);
    }

    public RemoveCategoryCommand(int categoryId, Integer destinationId) {
        this.categoryId = categoryId;
        this.destinationId = destinationId;
    }
    
    @Override
    protected void write(Connection connection) throws SQLException {
        if (destinationId == null) {
            ensureCategoryIsEmpty(connection);
        } else {
            moveProducts(connection);
        }

        String deleteCategorySql = "DELETE FROM categoria WHERE id_categoria = ?";
        
        int affectedRows;
        try (PreparedStatement deleteStatement = connection.prepareStatement(deleteCategorySql)) {
            deleteStatement.setInt(1, categoryId);
            affectedRows = deleteStatement.executeUpdate();
        }
        
        if (affectedRows == 0) {
            throw new SQLException("Category not found: " + categoryId);
        }
    }

    private void ensureCategoryIsEmpty(Connection connection) throws SQLException {
        String productsSql = "SELECT 1 FROM producto WHERE id_categoria = ? LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(productsSql)) {
            statement.setInt(1, categoryId);
            try (ResultSet products = statement.executeQuery()) {
                if (products.next()) {
                    throw new SQLException("La categoría tiene productos asociados. Elegí una categoría de destino.");
                }
            }
        }
    }

    private void moveProducts(Connection connection) throws SQLException {
        if (destinationId == categoryId) {
            throw new SQLException("La categoría de destino debe ser distinta de la que se elimina.");
        }
        String destinationSql = "SELECT 1 FROM categoria WHERE id_categoria = ?";
        try (PreparedStatement statement = connection.prepareStatement(destinationSql)) {
            statement.setInt(1, destinationId);
            try (ResultSet destination = statement.executeQuery()) {
                if (!destination.next()) {
                    throw new SQLException("La categoría de destino ya no existe.");
                }
            }
        }

        String moveSql = "UPDATE producto SET id_categoria = ? WHERE id_categoria = ?";
        try (PreparedStatement statement = connection.prepareStatement(moveSql)) {
            statement.setInt(1, destinationId);
            statement.setInt(2, categoryId);
            statement.executeUpdate();
        }
    }
}
