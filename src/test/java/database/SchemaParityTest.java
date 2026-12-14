package database;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The integration tests create their tables through {@link TestDatabaseConnection} (H2),
 * while the application creates them through {@link DatabaseConnection} (SQLite).
 * When the two schemas drift apart, a test can pass on H2 and fail on the catalog.
 */
class SchemaParityTest {
    private static final Set<String> TABLES = Set.of("categoria", "producto", "movimiento");

    /** Columns that only exist in the H2 test schema and are not read by the application. */
    private static final Map<String, Set<String>> TEST_ONLY_COLUMNS = Map.of(
        "categoria", Set.of("descripcion"),
        "movimiento", Set.of("id_categoria")
    );

    @Test
    void theH2SchemaKeepsEveryProductionColumnAndOnlyTheKnownExtras() throws Exception {
        Map<String, Set<String>> production = columns(sqliteSchema());
        Map<String, Set<String>> tests = columns(h2Schema());

        assertThat(production.keySet()).containsExactlyInAnyOrderElementsOf(TABLES);
        assertThat(tests.keySet()).containsExactlyInAnyOrderElementsOf(TABLES);

        for (String table : TABLES) {
            Set<String> expected = new TreeSet<>(production.get(table));
            expected.addAll(TEST_ONLY_COLUMNS.getOrDefault(table, Set.of()));

            assertThat(tests.get(table))
                .as("columnas de %s en el esquema de pruebas H2", table)
                .containsExactlyInAnyOrderElementsOf(expected);
        }
    }

    @Test
    void bothSchemasStoreTheSameLongCodeWithLeadingZeros() throws Exception {
        String code = "0000000000000000000123";

        for (Connection connection : new Connection[] {sqliteSchema(), h2Schema()}) {
            try (connection) {
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO producto (id_producto, nombre, precio_costo, precio_venta, cantidad_stock)"
                            + " VALUES (?, ?, 0, 1500, 0)")) {
                    insert.setString(1, code);
                    insert.setString(2, "Código largo");
                    insert.executeUpdate();
                }
                try (PreparedStatement select = connection.prepareStatement(
                        "SELECT id_producto FROM producto WHERE id_producto = ?")) {
                    select.setString(1, code);
                    try (ResultSet result = select.executeQuery()) {
                        assertThat(result.next()).isTrue();
                        assertThat(result.getString(1)).isEqualTo(code);
                    }
                }
            }
        }
    }

    private static Map<String, Set<String>> columns(Connection connection) throws SQLException {
        Map<String, Set<String>> columnsByTable = new LinkedHashMap<>();

        try (connection) {
            for (String table : TABLES) {
                columnsByTable.put(table, new TreeSet<>());
            }
            try (ResultSet result = connection.getMetaData().getColumns(null, null, "%", "%")) {
                while (result.next()) {
                    String table = result.getString("TABLE_NAME").toLowerCase(Locale.ROOT);
                    if (!TABLES.contains(table)) {
                        continue;
                    }
                    String column = result.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                    columnsByTable.get(table).add(column);
                }
            }
        }
        return columnsByTable;
    }

    private static Connection sqliteSchema() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.createTablesIfNotExist(connection);
        return connection;
    }

    private static Connection h2Schema() throws SQLException {
        Connection connection = DriverManager.getConnection(
            "jdbc:h2:mem:parity-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        TestDatabaseConnection.createTables(connection);
        return connection;
    }
}
