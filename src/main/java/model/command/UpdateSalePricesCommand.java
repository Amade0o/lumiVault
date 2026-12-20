package model.command;

import model.SalePriceAdjustment.Change;

import java.sql.Connection;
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
        for (Change change : changes) {
            UpdatePriceCommand.writePreviewedSalePrice(connection, change);
        }
    }
}
