package database;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Two shortcuts can start two copies of the program over the same catalog.
 * SQLite serializes those connections; the catalog must keep the last
 * committed price instead of mixing or losing writes.
 */
class DoubleInstanceTest {
    @TempDir Path directory;

    private String url;

    @BeforeEach
    void createCatalog() throws SQLException {
        url = "jdbc:sqlite:" + directory.resolve("lumivault.db");
        try (Connection connection = DriverManager.getConnection(url)) {
            DatabaseConnection.createTablesIfNotExist(connection);
            addProduct(connection, "000123", 8000);
        }
    }

    @Test
    void theSecondInstanceSeesThePriceOnlyAfterTheFirstOneCommits() throws Exception {
        try (Connection first = DriverManager.getConnection(url);
             Connection second = DriverManager.getConnection(url)) {

            first.setAutoCommit(false);
            updatePrice(first, "000123", 9000);

            assertThat(salePrice(second, "000123")).isEqualTo(8000);

            first.commit();

            assertThat(salePrice(second, "000123")).isEqualTo(9000);
        }
    }

    @Test
    void aSecondWriterIsRejectedWhileTheFirstOneHasNotCommittedAndThenSucceeds() throws Exception {
        try (Connection first = DriverManager.getConnection(url);
             Connection second = DriverManager.getConnection(url)) {

            try (Statement statement = second.createStatement()) {
                statement.execute("PRAGMA busy_timeout = 0");
            }

            first.setAutoCommit(false);
            updatePrice(first, "000123", 9000);

            assertThatThrownBy(() -> updatePrice(second, "000123", 7000))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("locked");

            first.commit();
            updatePrice(second, "000123", 7000);

            assertThat(salePrice(first, "000123")).isEqualTo(7000);
        }

        try (Connection check = DriverManager.getConnection(url);
             Statement statement = check.createStatement()) {
            try (ResultSet integrity = statement.executeQuery("PRAGMA integrity_check")) {
                assertThat(integrity.next()).isTrue();
                assertThat(integrity.getString(1)).isEqualTo("ok");
            }
            try (ResultSet products = statement.executeQuery("SELECT COUNT(*) FROM producto")) {
                assertThat(products.next()).isTrue();
                assertThat(products.getInt(1)).isEqualTo(1);
            }
        }
    }

    private static void addProduct(Connection connection, String code, double salePrice) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO producto (id_producto, nombre, precio_costo, precio_venta, cantidad_stock)"
                    + " VALUES (?, ?, 0, ?, 0)")) {
            insert.setString(1, code);
            insert.setString(2, "Producto " + code);
            insert.setDouble(3, salePrice);
            insert.executeUpdate();
        }
    }

    private static void updatePrice(Connection connection, String code, double salePrice) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE producto SET precio_venta = ? WHERE id_producto = ?")) {
            update.setDouble(1, salePrice);
            update.setString(2, code);
            update.executeUpdate();
        }
    }

    private static double salePrice(Connection connection, String code) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT precio_venta FROM producto WHERE id_producto = ?")) {
            select.setString(1, code);
            try (ResultSet result = select.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("No existe el producto " + code);
                }
                return result.getDouble(1);
            }
        }
    }
}
