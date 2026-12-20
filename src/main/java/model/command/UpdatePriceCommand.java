package model.command;

import database.DatabaseConnection;
import model.Product;
import model.SalePriceAdjustment.Change;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Command to update product prices in the database.
 * Updates both cost price and sale price for a specific product.
 * Records the price change in the movement history.
 */
public class UpdatePriceCommand implements Command {
    
    private final String productId;
    private final Double newCostPrice;
    private final Double newSalePrice;
    
    /**
     * Creates a new UpdatePriceCommand.
     * 
     * @param product The product with ID set
     * @param newCostPrice The new cost price
     * @param newSalePrice The new sale price
     */
    public UpdatePriceCommand(Product product, double newCostPrice, double newSalePrice) {
        this(product.getId(), newCostPrice, newSalePrice);
    }

    public UpdatePriceCommand(Product product, double newSalePrice) {
        this(product.getId(), null, newSalePrice);
    }

    public static UpdatePriceCommand costOnly(Product product, double newCostPrice) {
        return new UpdatePriceCommand(product.getId(), newCostPrice, null);
    }

    private UpdatePriceCommand(String productId, Double newCostPrice, Double newSalePrice) {
        this.productId = productId;
        this.newCostPrice = newCostPrice;
        this.newSalePrice = newSalePrice;
    }
    
    @Override
    public void execute() throws SQLException {
        validatePrices();
        if (productId == null || productId.isBlank()) {
            throw new SQLException("El ID del producto es requerido");
        }

        Connection connection = DatabaseConnection.getInstance().getConnection();
        if (!connection.getAutoCommit()) {
            updateWithinExistingTransaction(connection);
            return;
        }

        connection.setAutoCommit(false);
        try {
            savePricesAndHistory(connection);
            connection.commit();
        } catch (SQLException | RuntimeException failure) {
            connection.rollback();
            connection.setAutoCommit(true);
            throw failure;
        }
        connection.setAutoCommit(true);
    }

    static void writePreviewedSalePrice(Connection connection, Change change) throws SQLException {
        UpdatePriceCommand command = new UpdatePriceCommand(change.code(), null, change.newPrice());
        command.validatePrices();
        PreviousPrices previous = command.readPreviousPrices(connection);
        if (previous.sale() != change.previousPrice() || !Objects.equals(previous.categoryId(), change.categoryId())) {
            throw new SQLException("El catálogo cambió desde la vista previa: " + change.code());
        }
        command.updateProductPrices(connection);
        command.recordPriceChangeMovement(connection, previous);
    }

    private void updateWithinExistingTransaction(Connection connection) throws SQLException {
        Savepoint start = connection.setSavepoint();
        try {
            savePricesAndHistory(connection);
        } catch (SQLException | RuntimeException failure) {
            connection.rollback(start);
            connection.releaseSavepoint(start);
            throw failure;
        }
        connection.releaseSavepoint(start);
    }

    private void savePricesAndHistory(Connection connection) throws SQLException {
        PreviousPrices previous = readPreviousPrices(connection);
        if (newSalePrice == null) {
            if (newCostPrice == previous.cost()) {
                return;
            }
            if (previous.sale() > 0 && previous.sale() < newCostPrice) {
                throw new SQLException("El precio de venta no puede ser menor que el de compra.");
            }
        } else if (newCostPrice == null && newSalePrice == previous.sale()) {
            return;
        }
        updateProductPrices(connection);
        recordPriceChangeMovement(connection, previous);
    }
    
    /**
     * Validates that prices are positive.
     */
    private void validatePrices() throws SQLException {
        if ((newSalePrice != null && !Double.isFinite(newSalePrice)) || (newCostPrice != null && !Double.isFinite(newCostPrice))) {
            throw new SQLException("Los precios de costo y venta deben ser números finitos");
        }
        if (newCostPrice != null && newCostPrice < 0) {
            throw new SQLException("El precio de costo no puede ser negativo");
        }
        if (newSalePrice != null && newSalePrice < 0) {
            throw new SQLException("El precio de venta no puede ser negativo");
        }
        if (newCostPrice != null && newSalePrice != null && newSalePrice > 0 && newSalePrice < newCostPrice) {
            throw new SQLException("El precio de venta no puede ser menor que el precio de costo");
        }
    }
    
    private record PreviousPrices(double cost, double sale, Integer categoryId) {}

    private PreviousPrices readPreviousPrices(Connection connection) throws SQLException {
        String sql = "SELECT precio_costo, precio_venta, id_categoria FROM producto WHERE id_producto = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, productId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Producto con ID " + productId + " no existe");
                }
                double cost = result.getDouble("precio_costo");
                double sale = result.getDouble("precio_venta");
                int categoryId = result.getInt("id_categoria");
                return new PreviousPrices(cost, sale, result.wasNull() ? null : categoryId);
            }
        }
    }

    /**
     * Updates the product prices in the database.
     */
    private void updateProductPrices(Connection connection) throws SQLException {
        String updateSql;
        if (newSalePrice == null) {
            updateSql = "UPDATE producto SET precio_costo = ? WHERE id_producto = ?";
        } else if (newCostPrice == null) {
            updateSql = "UPDATE producto SET precio_venta = ? WHERE id_producto = ?";
        } else {
            updateSql = "UPDATE producto SET precio_venta = ?, precio_costo = ? WHERE id_producto = ?";
        }

        try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
            int index = 1;
            if (newSalePrice != null) {
                statement.setDouble(index++, newSalePrice);
            }
            if (newCostPrice != null) {
                statement.setDouble(index++, newCostPrice);
            }
            statement.setString(index, productId);

            int rowsAffected = statement.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("No se pudo actualizar el precio del producto");
            }
        }
    }
    
    /**
     * Records the price change in the movement history.
     */
    private void recordPriceChangeMovement(Connection connection, PreviousPrices previous) throws SQLException {
        String insertMovementSql = """
            INSERT INTO movimiento (id_producto, tipo, cantidad, fecha, descripcion)
            VALUES (?, ?, ?, ?, ?)
            """;
        
        try (PreparedStatement statement = connection.prepareStatement(insertMovementSql)) {
            statement.setString(1, productId);
            statement.setString(2, "PRICE_UPDATE");
            statement.setInt(3, 0);
            statement.setString(4, LocalDateTime.now().toString());
            
            String observations;
            if (newSalePrice == null) {
                observations = String.format("Actualización de precio de compra: $%.2f → $%.2f", previous.cost(), newCostPrice);
            } else if (newCostPrice == null) {
                observations = String.format("Actualización de precio de venta: $%.2f → $%.2f", previous.sale(), newSalePrice);
            } else {
                observations = String.format("Actualización de precios: Costo $%.2f → $%.2f, Venta $%.2f → $%.2f",
                    previous.cost(), newCostPrice, previous.sale(), newSalePrice);
            }
            statement.setString(5, observations);
            
            statement.executeUpdate();
        }
   }
}
