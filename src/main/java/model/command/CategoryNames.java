package model.command;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Locale;

final class CategoryNames {
    private CategoryNames() {}

    static void validate(Connection connection, String name, int excludedId) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new SQLException("Ingresá un nombre para la categoría.");
        }

        String candidate = nameForComparison(name);
        try (Statement statement = connection.createStatement();
             ResultSet categories = statement.executeQuery("SELECT id_categoria, nombre FROM categoria")) {
            while (categories.next()) {
                String existing = categories.getString("nombre");
                if (categories.getInt("id_categoria") != excludedId && candidate.equals(nameForComparison(existing))) {
                    throw new SQLIntegrityConstraintViolationException("Ya existe la categoría «" + existing + "».");
                }
            }
        }
    }

    // Solo para comparar. Conserva la ñ y el nombre original en el catálogo.
    private static String nameForComparison(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFC);
        return normalized.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT)
            .replace('á', 'a').replace('é', 'e').replace('í', 'i')
            .replace('ó', 'o').replace('ú', 'u');
    }
}
