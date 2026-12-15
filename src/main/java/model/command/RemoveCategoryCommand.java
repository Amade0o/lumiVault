package model.command;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Solo se pueden eliminar categorías vacías.
public class RemoveCategoryCommand extends CatalogCommand {
    
    private final int categoryId;
    
    public RemoveCategoryCommand(int categoryId) {
        this.categoryId = categoryId;
    }
    
    @Override
    protected void write(Connection connection) throws SQLException {
        String productsSql = "SELECT 1 FROM producto WHERE id_categoria = ? LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(productsSql)) {
            statement.setInt(1, categoryId);
            try (ResultSet products = statement.executeQuery()) {
                if (products.next()) {
                    throw new SQLException("La categoría tiene productos asociados. Solo se pueden eliminar categorías vacías.");
                }
            }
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
}
