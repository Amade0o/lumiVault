package model.command;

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
        String deleteMovementsSql = "DELETE FROM movimiento WHERE id_producto = ?";
        try (PreparedStatement statement = connection.prepareStatement(deleteMovementsSql)) {
            statement.setString(1, productId);
            statement.executeUpdate();
        }
        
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
