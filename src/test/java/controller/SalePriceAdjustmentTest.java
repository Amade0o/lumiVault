package controller;

import database.DatabaseConnection;
import model.Category;
import model.Product;
import model.Movement;
import model.SalePriceAdjustment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.io.TempDir;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class SalePriceAdjustmentTest {
    private Connection connection;
    private final Controller controller = new Controller();
    private final Category category = new Category(0, "Iluminación");

    @TempDir Path directory;
    private String databaseUrl;

    @BeforeEach
    void setUp() throws SQLException {
        databaseUrl = "jdbc:sqlite:" + directory.resolve("catalog.db");
        connection = DriverManager.getConnection(databaseUrl);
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
    void addsTheSameAmountOnlyToChosenProductsWithAPrice() throws SQLException {
        var selected = List.of(product("00123"), product("00800"));
        var preview = SalePriceAdjustment.previewIncrease(selected, new BigDecimal("5.15"));
        assertThat(preview.changes()).singleElement()
            .satisfies(change -> assertThat(change.newPrice()).isEqualTo(125.25));
        assertThat(preview.unpriced()).extracting(SalePriceAdjustment.ReviewedPrice::code).containsExactly("00800");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);

        controller.updateSalePrices(preview);
        assertThat(product("00123").getSalePrice()).isEqualTo(125.25);
        assertThat(product("00123").getStockQuantity()).isEqualTo(4);
        assertThat(product("00123").getCostPrice()).isZero();
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(product("00800").getSalePrice()).isZero();
        assertThat(priceHistory("00123")).hasSize(1);
        assertThat(priceHistory("123")).isEmpty();
        assertThat(priceHistory("00800")).isEmpty();
    }

    @Test
    void rejectsInvalidFixedIncreases() throws SQLException {
        List<Product> products = controller.getAllProducts();
        for (String invalid : List.of("0", "-5", "0.001", "1E400")) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewIncrease(products, new BigDecimal(invalid)))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void datesOnlyEffectiveSaleChanges() throws SQLException {
        LocalDate today = LocalDate.now();
        assertThat(product("123").getSalePriceChangedOn()).isEqualTo(today);
        assertThat(product("00800").getSalePriceChangedOn()).isNull();
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE producto SET fecha_cambio_venta = '2020-01-02' WHERE id_producto = '123'");
        }
        Product existing = product("123");
        controller.updatePrice(existing, 2, 200);
        controller.updateCostPrice(existing, 3);
        controller.updateSalePrice(existing, 200);
        assertThat(product("123").getSalePriceChangedOn()).isEqualTo(LocalDate.of(2020, 1, 2));

        controller.updateSalePrices(SalePriceAdjustment.preview(controller.getAllProducts(), "10"));
        assertThat(product("123").getSalePriceChangedOn()).isEqualTo(today);
        assertThat(product("00800").getSalePriceChangedOn()).isNull();
        controller.updateSalePrice(product("00800"), 50);
        assertThat(product("00800").getSalePriceChangedOn()).isEqualTo(today);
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

        controller.updateSalePrices(preview);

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
        assertThat(preview.unpriced()).extracting(SalePriceAdjustment.ReviewedPrice::code).containsExactly("00800");
        controller.updateSalePrices(preview);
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
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE producto SET fecha_cambio_venta = NULL");
        }
        var preview = SalePriceAdjustment.preview(List.of(product("00123"), product("123")), "10");
        try (var statement = connection.createStatement()) {
            statement.execute("""
                CREATE TEMP TRIGGER reject_second_price BEFORE INSERT ON movimiento
                WHEN NEW.id_producto = '123'
                BEGIN SELECT RAISE(ABORT, 'fallo en el segundo producto'); END
                """);
        }

        assertThatThrownBy(() -> controller.updateSalePrices(preview)).isInstanceOf(SQLException.class);
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(product("00123").getSalePriceChangedOn()).isNull();
        assertThat(product("123").getSalePriceChangedOn()).isNull();
        assertThat(priceHistory("00123")).isEmpty();
        assertThat(priceHistory("123")).isEmpty();
    }

    @Test
    void rejectsAnOutdatedPreviewWithoutOverwritingTheNewerPrice() throws SQLException {
        Product second = product("123");
        var preview = SalePriceAdjustment.preview(List.of(product("00123"), second), "10");
        controller.updateSalePrice(second, 220);

        assertThatThrownBy(() -> controller.updateSalePrices(preview))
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
        assertThatThrownBy(() -> controller.updateSalePrices(oldPreview))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("00123")).isEmpty();

        var freshPreview = SalePriceAdjustment.preview(List.of(product("123")), "10");
        controller.updateSalePrices(freshPreview);
        assertThat(product("123").getSalePrice()).isEqualTo(220);
        assertThat(product("123").getCategory()).isNull();
        assertThat(priceHistory("123")).hasSize(1);
    }

    @Test
    void rejectsReplacementEvenWhenAllVisibleFieldsMatch() throws SQLException {
        var preview = SalePriceAdjustment.preview(controller.getAllProducts(), "10");
        try (Connection other = DriverManager.getConnection(databaseUrl)) {
            DatabaseConnection.setTestConnection(other);
            controller.executeCommand(CommandType.REMOVE_PRODUCT, "123");
            addProduct("123", 200);
        }
        DatabaseConnection.setTestConnection(connection);

        assertThatThrownBy(() -> controller.updateSalePrices(preview))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("123")).isEmpty();
        assertThat(priceHistory("00123")).isEmpty();

        var fresh = SalePriceAdjustment.preview(controller.getAllProducts(), "10");
        controller.updateSalePrices(fresh);
        assertThat(product("123").getSalePrice()).isEqualTo(220);
        assertThat(priceHistory("123")).hasSize(1);
    }

    @Test
    void rejectsPreviewWhenAnotherConnectionPricesAnOmittedProduct() throws SQLException {
        var preview = SalePriceAdjustment.preview(controller.getAllProducts(), "10");
        try (Connection other = DriverManager.getConnection(databaseUrl)) {
            DatabaseConnection.setTestConnection(other);
            controller.updateSalePrice(product("00800"), 50);
        }
        DatabaseConnection.setTestConnection(connection);

        assertThatThrownBy(() -> controller.updateSalePrices(preview))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00800").getSalePrice()).isEqualTo(50);
        assertThat(priceHistory("00800")).hasSize(1);
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(priceHistory("00123")).isEmpty();
        assertThat(priceHistory("123")).isEmpty();

        var fresh = SalePriceAdjustment.preview(controller.getAllProducts(), "10");
        controller.updateSalePrices(fresh);
        assertThat(product("00800").getSalePrice()).isEqualTo(55);
        assertThat(priceHistory("00800")).hasSize(2);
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
