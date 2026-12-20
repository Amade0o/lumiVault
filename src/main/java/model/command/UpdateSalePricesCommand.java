package model.command;

import database.ProductHistory;
import model.SalePriceAdjustment.Preview;
import model.SalePriceAdjustment.ReviewedPrice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** Comprueba lo que vio Marcelo y guarda los cambios y su historial en una sola transacción. */
public final class UpdateSalePricesCommand extends CatalogCommand {
    private final Preview preview;

    public UpdateSalePricesCommand(Preview preview) {
        this.preview = preview;
    }

    @Override
    protected void write(Connection connection) throws SQLException {
        verifyPreview(connection);
        String date = LocalDate.now().toString();
        String sql = "UPDATE producto SET precio_venta = ?, fecha_cambio_venta = ? WHERE id_producto = ?";
        try (PreparedStatement update = connection.prepareStatement(sql)) {
            for (ReviewedPrice change : preview.changes()) {
                if (!Double.isFinite(change.newPrice()) || change.newPrice() <= 0) {
                    throw new SQLException("Precio de venta inválido para " + change.code());
                }
                update.setDouble(1, change.newPrice());
                update.setString(2, date);
                update.setString(3, change.code());
                if (update.executeUpdate() != 1) {
                    throw new SQLException("No se pudo actualizar el precio de " + change.code());
                }
                MovementCommand.recordSalePriceChange(connection, change.code(), change.previousPrice(), change.newPrice());
            }
        }
    }

    private void verifyPreview(Connection connection) throws SQLException {
        String sql = """
            SELECT 1 FROM producto p WHERE p.id_producto = ? AND p.precio_venta = ?
            AND p.id_categoria IS NOT DISTINCT FROM ? AND %s = ?
            """.formatted(ProductHistory.CREATION_ID_FOR_PRODUCT);
        try (PreparedStatement check = connection.prepareStatement(sql)) {
            for (ReviewedPrice row : preview.products()) {
                check.setString(1, row.code());
                check.setDouble(2, row.previousPrice());
                check.setObject(3, row.categoryId());
                check.setLong(4, row.creationMovementId());
                try (ResultSet found = check.executeQuery()) {
                    if (!found.next()) {
                        throw new SQLException("El catálogo cambió desde la vista previa: " + row.code());
                    }
                }
            }
        }
    }
}
