package model.command;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

// Conserva el ID de la categoría y todos sus vínculos.
public class RenameCategoryCommand extends CatalogCommand {
    private final int categoryId;
    private final String name;

    public RenameCategoryCommand(int categoryId, String name) {
        this.categoryId = categoryId;
        this.name = name.strip();
    }

    @Override
    protected void write(Connection connection) throws SQLException {
        CategoryNames.validate(connection, name, categoryId);
        String sql = "UPDATE categoria SET nombre = ? WHERE id_categoria = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setInt(2, categoryId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("La categoría ya no existe.");
            }
        }
    }
}
