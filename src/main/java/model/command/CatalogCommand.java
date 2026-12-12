package model.command;

import database.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;

/** Saves all the changes from one product or category operation together. */
abstract class CatalogCommand implements Command {
    @Override
    public void execute() throws SQLException {
        Connection connection = DatabaseConnection.getInstance().getConnection();
        if (!connection.getAutoCommit()) {
            throw new SQLException("Hay otra operación pendiente en la conexión");
        }

        connection.setAutoCommit(false);
        try {
            write(connection);
            connection.commit();
        } catch (SQLException | RuntimeException failure) {
            connection.rollback();
            connection.setAutoCommit(true);
            throw failure;
        }
        connection.setAutoCommit(true);
    }

    protected abstract void write(Connection connection) throws SQLException;
}
