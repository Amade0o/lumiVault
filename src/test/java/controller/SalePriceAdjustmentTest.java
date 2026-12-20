package controller;

import database.DatabaseConnection;
import model.Category;
import model.Product;
import model.Movement;
import model.SalePriceAdjustment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class SalePriceAdjustmentTest {
    private Connection connection;
    private final Controller controller = new Controller();
    private final Category category = new Category(0, "Iluminación");

    @BeforeEach
    void setUp() throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.createTablesIfNotExist(connection);
        DatabaseConnection.setTestConnection(connection);
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        addProduct("00123", 120.10);
        addProduct("123", 200);
        addProduct("00800", 0);
    }

    @AfterEach
    void tearDown() throws SQLException {
        DatabaseConnection.clearTestConnection();
        connection.close();
    }

    @Test
    void previewsAndUpdatesOnlyTheChosenExactCode() throws SQLException {
        List<Product> selected = controller.searchProductsByNameOrCode(controller.getAllProducts(), "00123");
        var preview = SalePriceAdjustment.preview(selected, "+5");
        assertThat(preview.changes()).singleElement().satisfies(change -> {
            assertThat(change.code()).isEqualTo("00123");
            assertThat(change.previousPrice()).isEqualTo(120.10);
            assertThat(change.newPrice()).isEqualTo(126.11);
        });
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);

        controller.updateSalePrices(preview.changes());

        Product updated = product("00123");
        assertThat(updated.getSalePrice()).isEqualTo(126.11);
        assertThat(updated.getStockQuantity()).isEqualTo(4);
        assertThat(updated.getCostPrice()).isEqualTo(0);
        assertThat(updated.getCategory().getId()).isEqualTo(category.getId());
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(priceHistory("00123")).hasSize(1);
        assertThat(priceHistory("123")).isEmpty();
    }

    @Test
    void lowersPricesAndLeavesUnassignedProductsAndNoOpPricesUntouched() throws SQLException {
        List<Product> catalog = controller.getAllProducts();
        var preview = SalePriceAdjustment.preview(catalog, "-10,50");
        assertThat(preview.unpriced()).extracting(Product::getId).containsExactly("00800");
        controller.updateSalePrices(preview.changes());
        assertThat(product("00123").getSalePrice()).isEqualTo(107.49);
        assertThat(product("123").getSalePrice()).isEqualTo(179);
        assertThat(product("00800").getSalePrice()).isZero();
        assertThat(priceHistory("00800")).isEmpty();
        assertThat(SalePriceAdjustment.preview(catalog, "0").unchanged()).isEqualTo(2);
        assertThatThrownBy(() -> SalePriceAdjustment.preview(catalog, "-100"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SalePriceAdjustment.preview(catalog, "1.000,00"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rollsBackEarlierRowsWhenAHistoryWriteFails() throws SQLException {
        var preview = SalePriceAdjustment.preview(List.of(product("00123"), product("123")), "10");
        try (var statement = connection.createStatement()) {
            statement.execute("""
                CREATE TEMP TRIGGER reject_second_price BEFORE INSERT ON movimiento
                WHEN NEW.id_producto = '123'
                BEGIN SELECT RAISE(ABORT, 'fallo en el segundo producto'); END
                """);
        }

        assertThatThrownBy(() -> controller.updateSalePrices(preview.changes())).isInstanceOf(SQLException.class);
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(priceHistory("00123")).isEmpty();
        assertThat(priceHistory("123")).isEmpty();
    }

    @Test
    void rejectsAnOutdatedPreviewWithoutOverwritingTheNewerPrice() throws SQLException {
        Product second = product("123");
        var preview = SalePriceAdjustment.preview(List.of(product("00123"), second), "10");
        controller.updateSalePrice(second, 220);

        assertThatThrownBy(() -> controller.updateSalePrices(preview.changes()))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("123").getSalePrice()).isEqualTo(220);
        assertThat(priceHistory("00123")).isEmpty();
        assertThat(priceHistory("123")).hasSize(1);
    }

    @Test
    void checksTheCategoryEvenWhenItIsUnassigned() throws SQLException {
        var oldPreview = SalePriceAdjustment.preview(List.of(product("00123"), product("123")), "10");
        try (var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE producto SET id_categoria = NULL WHERE id_producto = '123'");
        }
        assertThatThrownBy(() -> controller.updateSalePrices(oldPreview.changes()))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("00123")).isEmpty();

        var freshPreview = SalePriceAdjustment.preview(List.of(product("123")), "10");
        controller.updateSalePrices(freshPreview.changes());
        assertThat(product("123").getSalePrice()).isEqualTo(220);
        assertThat(product("123").getCategory()).isNull();
        assertThat(priceHistory("123")).hasSize(1);
    }

    private void addProduct(String code, double price) throws SQLException {
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product(code, "Lámpara " + code, 0, price, 4, category));
    }

    private List<Movement> priceHistory(String code) throws SQLException {
        return controller.getMovementsForProduct(code).stream()
            .filter(movement -> movement.getType() == Movement.MovementType.PRICE_UPDATE).toList();
    }

    private Product product(String code) throws SQLException {
        return controller.findProductById(code).orElseThrow();
    }
}
