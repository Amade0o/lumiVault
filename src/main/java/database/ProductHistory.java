package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public final class ProductHistory {
    private ProductHistory() {}

    // Un alta nueva tiene otro movimiento aunque reutilice el código. En catálogos antiguos puede faltar el alta.
    public static final String CREATION_ID_FOR_PRODUCT = """
        (SELECT COALESCE(MAX(m.id_movimiento), 0) FROM movimiento m
         WHERE m.id_producto = p.id_producto AND m.tipo = 'PRODUCT_CREATED')
        """;

    private static final String KEEP_ORIGINAL_CODE = """
        UPDATE movimiento
        SET descripcion = COALESCE(descripcion || ' ', '') || '[Código original: ' || id_producto || ']',
            id_producto = NULL
        """;

    public static void detachProduct(Connection connection, String productId) throws SQLException {
        String sql = KEEP_ORIGINAL_CODE + "WHERE id_producto = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, productId);
            statement.executeUpdate();
        }
    }

    static void detachMissingProducts(Connection connection) throws SQLException {
        String sql = KEEP_ORIGINAL_CODE + """
            WHERE id_producto IS NOT NULL AND NOT EXISTS (
                SELECT 1 FROM producto WHERE producto.id_producto = movimiento.id_producto
            )
            """;
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}
