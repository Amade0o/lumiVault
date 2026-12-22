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
        var preview = SalePriceAdjustment.previewFixed(selected, new BigDecimal("5.15"));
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
    void subtractsTheSameAmountAndKeepsHistoryAndDate() throws SQLException {
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE producto SET fecha_cambio_venta = '2020-01-02' WHERE id_producto IN ('00123', '123')");
        }
        var selected = List.of(product("00123"), product("00800"));
        var amount = SalePriceAdjustment.parseFixedAmount("-20,10");
        var preview = SalePriceAdjustment.previewFixed(selected, amount);
        assertThat(preview.changes()).singleElement().satisfies(change -> {
            assertThat(change.code()).isEqualTo("00123");
            assertThat(change.previousPrice()).isEqualTo(120.10);
            assertThat(change.newPrice()).isEqualTo(100.0);
        });
        assertThat(preview.unpriced()).extracting(SalePriceAdjustment.ReviewedPrice::code).containsExactly("00800");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("00123").getSalePriceChangedOn()).isEqualTo(LocalDate.of(2020, 1, 2));

        controller.updateSalePrices(preview);
        Product updated = product("00123");
        assertThat(updated.getSalePrice()).isEqualTo(100.0);
        assertThat(updated.getSalePriceChangedOn()).isEqualTo(LocalDate.now());
        assertThat(updated.getStockQuantity()).isEqualTo(4);
        assertThat(updated.getCostPrice()).isZero();
        assertThat(product("123").getSalePrice()).isEqualTo(200);
        assertThat(product("123").getSalePriceChangedOn()).isEqualTo(LocalDate.of(2020, 1, 2));
        assertThat(product("00800").getSalePrice()).isZero();
        assertThat(priceHistory("00123")).hasSize(1);
        assertThat(priceHistory("123")).isEmpty();
        assertThat(priceHistory("00800")).isEmpty();
    }

    @Test
    void readsPositiveAndNegativeFixedAmountsWithCommaOrDot() {
        assertThat(SalePriceAdjustment.parseFixedAmount(" 500 ")).isEqualByComparingTo("500");
        assertThat(SalePriceAdjustment.parseFixedAmount("+125,50")).isEqualByComparingTo("125.50");
        assertThat(SalePriceAdjustment.parseFixedAmount("-20.10")).isEqualByComparingTo("-20.10");
        for (String invalid : List.of("", "abc", "0", "-0", "-", "1.500", "1,234", "5,555", "--5", "1E3")) {
            assertThatThrownBy(() -> SalePriceAdjustment.parseFixedAmount(invalid))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void rejectsInvalidFixedAmounts() throws SQLException {
        List<Product> products = controller.getAllProducts();
        for (String invalid : List.of("0", "0.001", "1E400")) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(products, new BigDecimal(invalid)))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void rejectsASubtractionThatLeavesNoPositiveSalePrice() throws SQLException {
        for (String amount : List.of("-120.10", "-120.11", "-500")) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(product("00123")), new BigDecimal(amount)))
                .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(SalePriceAdjustment.previewFixed(List.of(product("00800")), new BigDecimal("-500")).changes()).isEmpty();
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

    @Test
    void subtractsWithDotAndRecordsHistoryWithPreviousAndNewValues() throws SQLException {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00123")), SalePriceAdjustment.parseFixedAmount("-0.10"));

        controller.updateSalePrices(preview);

        Product updated = product("00123");
        assertThat(updated.getSalePrice()).isEqualTo(120.0);
        assertThat(updated.getName()).isEqualTo("Lámpara 00123");
        assertThat(updated.getCategory().getId()).isEqualTo(category.getId());
        assertThat(updated.getCategory().getName()).isEqualTo("Iluminación");
        assertThat(updated.getStockQuantity()).isEqualTo(4);
        assertThat(updated.getCostPrice()).isZero();
        assertThat(updated.getSalePriceChangedOn()).isEqualTo(LocalDate.now());
        assertThat(priceHistory("00123")).singleElement().satisfies(movement ->
            assertThat(movement.getDescription())
                .matches("Actualización de precio de venta: \\$120[.,]10 → \\$120[.,]00"));
    }

    @Test
    void subtractsFromUnassignedProductAndKeepsNullCategory() throws SQLException {
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE producto SET id_categoria = NULL WHERE id_producto = '123'");
        }
        Product unassigned = product("123");
        assertThat(unassigned.getCategory()).isNull();

        controller.updateSalePrices(SalePriceAdjustment.previewFixed(
            List.of(unassigned), SalePriceAdjustment.parseFixedAmount("-50,25")));

        Product updated = product("123");
        assertThat(updated.getSalePrice()).isEqualTo(149.75);
        assertThat(updated.getCategory()).isNull();
        assertThat(priceHistory("123")).hasSize(1);
        assertThat(priceHistory("00123")).isEmpty();
    }

    @Test
    void subtractsFromCodeWithLeadingZerosAndApostrophe() throws SQLException {
        addProduct("000A'B", 50);

        controller.updateSalePrices(SalePriceAdjustment.previewFixed(
            List.of(product("000A'B")), SalePriceAdjustment.parseFixedAmount("-5,25")));

        assertThat(product("000A'B").getSalePrice()).isEqualTo(44.75);
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("000A'B")).hasSize(1);
        assertThat(priceHistory("00123")).isEmpty();
    }

    @Test
    void addsUsingParsedAmountWithPlusSignAndLeadingZeros() throws SQLException {
        controller.updateSalePrices(SalePriceAdjustment.previewFixed(
            List.of(product("00123")), SalePriceAdjustment.parseFixedAmount("+00010,50")));

        assertThat(product("00123").getSalePrice()).isEqualTo(130.60);
        assertThat(priceHistory("00123")).hasSize(1);
    }

    @Test
    void addingAndSubtractingTheSameAmountRestoresTheOriginalPrice() throws SQLException {
        controller.updateSalePrices(SalePriceAdjustment.previewFixed(
            List.of(product("00123")), SalePriceAdjustment.parseFixedAmount("15,25")));
        assertThat(product("00123").getSalePrice()).isEqualTo(135.35);

        controller.updateSalePrices(SalePriceAdjustment.previewFixed(
            List.of(product("00123")), SalePriceAdjustment.parseFixedAmount("-15,25")));

        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("00123")).hasSize(2);
    }

    @Test
    void selectedUnpricedProductProducesNoChangesAndNoHistory() throws SQLException {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00800")), SalePriceAdjustment.parseFixedAmount("-5"));
        assertThat(preview.changes()).isEmpty();
        assertThat(preview.unpriced()).hasSize(1);

        controller.updateSalePrices(preview);

        assertThat(product("00800").getSalePrice()).isZero();
        assertThat(product("00800").getSalePriceChangedOn()).isNull();
        assertThat(priceHistory("00800")).isEmpty();
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(priceHistory("00123")).isEmpty();
    }

    @Test
    void subtractionRollsBackAllProductsWhenSecondHistoryWriteFails() throws SQLException {
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE producto SET fecha_cambio_venta = NULL");
        }
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00123"), product("123")), SalePriceAdjustment.parseFixedAmount("-10"));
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
    void rejectsOutdatedFixedSubtractionPreview() throws SQLException {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00123"), product("123")), SalePriceAdjustment.parseFixedAmount("-10"));
        controller.updateSalePrice(product("123"), 220);

        assertThatThrownBy(() -> controller.updateSalePrices(preview))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
        assertThat(product("123").getSalePrice()).isEqualTo(220);
        assertThat(priceHistory("00123")).isEmpty();
        assertThat(priceHistory("123")).hasSize(1);
    }

    @Test
    void rejectsFixedPreviewWhenOmittedUnpricedProductGetsPrice() throws SQLException {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00123"), product("00800")), SalePriceAdjustment.parseFixedAmount("-5"));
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
        assertThat(priceHistory("00123")).isEmpty();
    }

    @Test
    void confirmingTheSameFixedPreviewTwiceAppliesItOnlyOnce() throws SQLException {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("00123")), SalePriceAdjustment.parseFixedAmount("-10"));
        controller.updateSalePrices(preview);
        assertThat(product("00123").getSalePrice()).isEqualTo(110.10);
        assertThat(priceHistory("00123")).hasSize(1);

        assertThatThrownBy(() -> controller.updateSalePrices(preview))
            .isInstanceOf(SQLException.class).hasMessageContaining("catálogo cambió");
        assertThat(product("00123").getSalePrice()).isEqualTo(110.10);
        assertThat(priceHistory("00123")).hasSize(1);
    }

    @Test
    void rejectsFixedPreviewWithInvalidResultingPriceBeforeWriting() throws SQLException {
        Product current = product("00123");
        for (double invalid : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            var row = new SalePriceAdjustment.ReviewedPrice(current.getId(), current.getName(),
                current.getCategory().getId(), current.getCreationMovementId(), current.getSalePrice(), invalid);
            var preview = new SalePriceAdjustment.Preview(List.of(row));

            assertThatThrownBy(() -> controller.updateSalePrices(preview))
                .isInstanceOf(SQLException.class).hasMessageContaining("Precio de venta inválido");
            assertThat(product("00123").getSalePrice()).isEqualTo(120.10);
            assertThat(priceHistory("00123")).isEmpty();
        }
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
