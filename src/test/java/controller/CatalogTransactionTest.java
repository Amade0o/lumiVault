package controller;

import database.DatabaseConnection;
import model.Category;
import model.Movement;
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
    void nonFinitePricesCannotChangeTheCatalogOrHistory() throws SQLException {
        Controller controller = new Controller();
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        int previousHistory = productHistoryCount();
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY}) {
            for (double[] prices : new double[][]{{invalid, 30}, {0, invalid}}) {
                Product input = new Product("00099", "Prueba", prices[0], prices[1], 0, null);
                assertThrows(SQLException.class, () -> controller.executeCommand(CommandType.ADD_PRODUCT, input));
                assertThrows(SQLException.class, () -> controller.updatePrice(product, prices[0], prices[1]));
            }
        }
        assertEquals(1, value("SELECT count(*) FROM producto"));
        assertEquals(1, value("SELECT count(*) FROM producto WHERE precio_costo = 10 AND precio_venta = 25"));
        assertEquals(previousHistory, productHistoryCount());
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
    void failedStockOperationsLeaveStockAndHistoryIntact() throws SQLException {
        product.setStockQuantity(0);
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        Controller controller = new Controller();
        Movement movement = new Movement();
        movement.setProduct(product);
        movement.setQuantity(1);
        movement.setType(Movement.MovementType.STOCK_EXIT);
        int previousCount = productHistoryCount();
        int previousId = movement.getId();

        SQLException failure = assertThrows(SQLException.class,
            () -> controller.executeCommand(CommandType.REMOVE_STOCK, movement));
        assertTrue(failure.getMessage().contains("Insufficient stock"));
        assertEquals(0, stock());
        assertEquals(previousCount, productHistoryCount());
        assertEquals(previousId, movement.getId());

        movement.setType(Movement.MovementType.STOCK_ENTRY);
        reject("UPDATE OF cantidad_stock ON producto");
        assertRejected(() -> controller.executeCommand(CommandType.ADD_STOCK, movement));
        assertEquals(0, stock());
        assertEquals(previousCount, productHistoryCount());
        assertEquals(previousId, movement.getId());
        allowWrites();

        controller.executeCommand(CommandType.ADD_STOCK, movement);
        assertEquals(1, stock());
        assertTrue(movement.getId() > 0);
        movement.setType(Movement.MovementType.STOCK_EXIT);
        controller.executeCommand(CommandType.REMOVE_STOCK, movement);
        assertEquals(0, stock());
        assertEquals(previousCount + 2, productHistoryCount());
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
    void reusedBarcodeOnlyShowsTheNewProductsHistory() throws SQLException {
        Controller controller = new Controller();
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        new RemoveProductCommand(product.getId()).execute();
        var archived = controller.getAllMovements().stream()
            .filter(m -> m.getDescription().endsWith("[Código original: 00123]"))
            .toList();
        assertEquals(2, archived.size());
        assertTrue(archived.stream().allMatch(m -> m.getProduct() == null));

        Product replacement = new Product("00123", "Otro producto", 0, 30, 0, category);
        new AddProductCommand(replacement).execute();
        var currentHistory = controller.getMovementsForProduct("00123");
        assertEquals(1, currentHistory.size());
        assertEquals("Otro producto", currentHistory.get(0).getProduct().getName());
    }

    @Test
    void saleOnlyEditsKeepCostAndHistoryConsistent() throws SQLException {
        Controller controller = new Controller();
        new AddCategoryCommand(category).execute();
        new AddProductCommand(product).execute();
        int history = productHistoryCount();

        reject("INSERT ON movimiento");
        assertRejected(() -> controller.updateSalePrice(product, 5.50));
        assertEquals(1, value("SELECT count(*) FROM producto WHERE precio_costo = 10 AND precio_venta = 25"));
        assertEquals(history, productHistoryCount());

        allowWrites();
        controller.updateSalePrice(product, 5.50);
        Product saved = controller.findProductById(product.getId()).orElseThrow();
        assertEquals(10, saved.getCostPrice());
        assertEquals(5.50, saved.getSalePrice());
        assertEquals(product.getStockQuantity(), saved.getStockQuantity());
        assertEquals(category.getId(), saved.getCategory().getId());
        assertEquals(history + 1, productHistoryCount());

        controller.updateSalePrice(product, 5.50);
        assertEquals(history + 1, productHistoryCount());
    }

    @Test
    void categoryTransferRollsBackIfDeletionFails() throws SQLException {
        Category destination = new Category(0, "Otros");
        new AddCategoryCommand(category).execute();
        new AddCategoryCommand(destination).execute();
        new AddProductCommand(product).execute();
        int history = productHistoryCount();
        Controller controller = new Controller();

        assertThrows(SQLException.class, () -> controller.removeCategory(category.getId(), category.getId()));
        assertThrows(SQLException.class, () -> controller.removeCategory(category.getId(), 999));
        reject("DELETE ON categoria");
        assertRejected(() -> controller.removeCategory(category.getId(), destination.getId()));
        assertEquals(2, value("SELECT count(*) FROM categoria"));
        assertEquals(category.getId(), value("SELECT id_categoria FROM producto"));
        assertEquals(history, productHistoryCount());

        allowWrites();
        controller.removeCategory(category.getId(), destination.getId());
        Product moved = controller.findProductById(product.getId()).orElseThrow();
        assertEquals(destination.getId(), moved.getCategory().getId());
        assertEquals(product.getSalePrice(), moved.getSalePrice());
        assertEquals(history, productHistoryCount());
        assertEquals(1, value("SELECT count(*) FROM categoria"));
    }

    @Test
    void failedEmptyCategoryDeletionCanBeRetried() throws SQLException {
        new AddCategoryCommand(category).execute();
        RemoveCategoryCommand remove = new RemoveCategoryCommand(category.getId());
        reject("DELETE ON categoria");
        assertRejected(remove);
        assertTrue(connection.getAutoCommit());
        assertEquals(1, value("SELECT count(*) FROM categoria"));
        allowWrites();
        remove.execute();
        assertEquals(0, value("SELECT count(*) FROM categoria"));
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
