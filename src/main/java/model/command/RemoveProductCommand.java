package model.command;

import database.ProductHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Command to remove a product from the database.
 * Implements the Command Pattern.
 */
public class RemoveProductCommand extends CatalogCommand {
    
    private final String productId;
    
    public RemoveProductCommand(String productId) {
        this.productId = productId;
    }
    
    @Override
    protected void write(Connection connection) throws SQLException {
        ProductHistory.detachProduct(connection, productId);
        deleteProduct(connection);
    }

    private void deleteProduct(Connection connection) throws SQLException {
        String deleteProductSql = "DELETE FROM producto WHERE id_producto = ?";
        
        try (PreparedStatement statement = connection.prepareStatement(deleteProductSql)) {
            statement.setString(1, productId);
            int affectedRows = statement.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Product not found: " + productId);
            }
        }
    }
}
