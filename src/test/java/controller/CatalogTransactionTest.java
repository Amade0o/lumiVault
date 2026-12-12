package controller;

import database.DatabaseConnection;
import model.Category;
import model.Product;
import model.command.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class CatalogTransactionTest {
    private Connection connection;
    private final Category category = new Category(0, "Lámparas");
    private final Product product = new Product("00123", "LED", 10, 25, 3, category);

    @BeforeEach
    void openDatabase() throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.createTablesIfNotExist(connection);
        DatabaseConnection.setTestConnection(connection);
    }

    @AfterEach
    void closeDatabase() throws SQLException {
        DatabaseConnection.clearTestConnection();
        connection.close();
    }

    @Test
    void failedCategoryCreationLeavesNoCategoryOrId() throws SQLException {
        AddCategoryCommand add = new AddCategoryCommand(category);
        reject("INSERT ON movimiento");
        assertRejected(add);
        assertEquals(0, value("SELECT count(*) FROM categoria"));
        assertEquals(0, category.getId());
        allowWrites();
        add.execute();
        assertTrue(category.getId() > 0);
        assertEquals(1, value("SELECT count(*) FROM movimiento"));
    }

    @Test
    void failedInitialStockUndoesProductAndBothMovements() throws SQLException {
        new AddCategoryCommand(category).execute();
        AddProductCommand add = new AddProductCommand(product);
        reject("UPDATE OF cantidad_stock ON producto");
        assertRejected(add);
        assertEquals(0, value("SELECT count(*) FROM producto"));
        assertEquals(0, productHistoryCount());
        allowWrites();
        add.execute();
        assertEquals(3, stock());
        assertEquals(2, productHistoryCount());
    }

    @Test
    void failedProductDeletionRestoresStockAndOriginalMovements() throws SQLException {
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        RemoveProductCommand remove = new RemoveProductCommand(product.getId());
        reject("DELETE ON producto");
        assertRejected(remove);
        assertEquals(3, stock());
        assertEquals(2, productHistoryCount());
        assertEquals(0, value("SELECT count(*) FROM movimiento WHERE tipo = 'STOCK_EXIT'"));
        allowWrites();
        remove.execute();
        assertEquals(0, value("SELECT count(*) FROM producto"));
        assertEquals(0, productHistoryCount());
    }

    @Test
    void deletionNeedsNoNewHistoryEntry() throws SQLException {
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        reject("INSERT ON movimiento");
        new RemoveProductCommand(product.getId()).execute();
        assertEquals(0, value("SELECT count(*) FROM producto"));
        assertEquals(0, productHistoryCount());
    }

    @Test
    void failedCategoryDeletionPreservesLinks() throws SQLException {
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        RemoveCategoryCommand remove = new RemoveCategoryCommand(category.getId());
        reject("DELETE ON categoria");
        assertRejected(remove);
        assertTrue(connection.getAutoCommit());
        assertEquals(1, value("SELECT count(*) FROM categoria"));
        assertEquals(category.getId(), value("SELECT id_categoria FROM producto"));
        allowWrites();
        remove.execute();
        assertEquals(1, value("SELECT count(*) FROM producto WHERE id_categoria IS NULL"));
    }

    @Test
    void commandsLeaveAnAlreadyOpenOperationUntouched() throws SQLException {
        connection.setAutoCommit(false);
        try (var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO categoria (nombre) VALUES ('Pendiente')");
        }
        Command[] commands = {new AddCategoryCommand(category), new AddProductCommand(product),
            new RemoveProductCommand(product.getId()), new RemoveCategoryCommand(1)};
        for (Command command : commands) {
            SQLException error = assertThrows(SQLException.class, command::execute);
            assertTrue(error.getMessage().contains("otra operación pendiente"));
            assertFalse(connection.getAutoCommit());
            assertEquals(1, value("SELECT count(*) FROM categoria WHERE nombre = 'Pendiente'"));
        }
        connection.rollback();
        assertEquals(0, value("SELECT count(*) FROM categoria"));
    }

    private void reject(String event) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute("CREATE TEMP TRIGGER reject_write BEFORE " + event
                + " BEGIN SELECT RAISE(ABORT, 'write rejected'); END");
        }
    }

    private void assertRejected(Command command) {
        SQLException error = assertThrows(SQLException.class, command::execute);
        assertTrue(error.getMessage().contains("write rejected"), error.getMessage());
    }

    private void allowWrites() throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER reject_write");
        }
    }

    private int stock() throws SQLException {
        return value("SELECT cantidad_stock FROM producto WHERE id_producto = '00123'");
    }

    private int productHistoryCount() throws SQLException {
        return value("SELECT count(*) FROM movimiento WHERE id_producto = '00123'");
    }

    private int value(String sql) throws SQLException {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
            assertTrue(rows.next());
            return rows.getInt(1);
        }
    }
}
