package model.command;

import model.SalePriceAdjustment.Change;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/** Guarda los precios vistos en la revisión junto con todo su historial. */
public final class UpdateSalePricesCommand extends CatalogCommand {
    private final List<Change> changes;

    public UpdateSalePricesCommand(List<Change> changes) {
        this.changes = List.copyOf(changes);
    }

    @Override
    protected void write(Connection connection) throws SQLException {
        String sql = """
            UPDATE producto SET precio_venta = ?
            WHERE id_producto = ? AND precio_venta = ? AND id_categoria IS NOT DISTINCT FROM ?
            """;
        try (PreparedStatement update = connection.prepareStatement(sql)) {
            for (Change change : changes) {
                updateSalePrice(update, change);
                MovementCommand.recordSalePriceChange(connection, change.code(), change.previousPrice(), change.newPrice());
            }
        }
    }

    private void updateSalePrice(PreparedStatement update, Change change) throws SQLException {
        if (!Double.isFinite(change.newPrice()) || change.newPrice() < 0) {
            throw new SQLException("Precio de venta inválido para " + change.code());
        }
        update.setDouble(1, change.newPrice());
        update.setString(2, change.code());
        update.setDouble(3, change.previousPrice());
        update.setObject(4, change.categoryId());
        if (update.executeUpdate() == 0) {
            throw new SQLException("El catálogo cambió desde la vista previa: " + change.code());
        }
    }
}
