package model.command;

import model.Category;
import model.Movement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Command to add categories to the database.
 * Implements the Command Pattern.
 */
public class AddCategoryCommand extends CatalogCommand {

    private final Category categoryToAdd;
    private int generatedId;

    public AddCategoryCommand(Category category) {
        this.categoryToAdd = category;
    }

    @Override
    public void execute() throws SQLException {
        super.execute();
        categoryToAdd.setId(generatedId);
    }

    @Override
    protected void write(Connection connection) throws SQLException {
        generatedId = insertCategory(connection);
        recordCategoryCreationMovement(connection);
    }

    private int insertCategory(Connection connection) throws SQLException {
        validateCategory(connection);
        
        String insertCategorySql = """
            INSERT INTO categoria (nombre)
            VALUES (?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(
                insertCategorySql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, categoryToAdd.getName());

            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }
        throw new SQLException("No se obtuvo el ID de la categoría creada");
    }
    
    /**
     * Records a category creation movement.
     */
    private void recordCategoryCreationMovement(Connection connection) throws SQLException {
        Movement categoryCreatedMovement = new Movement();

        categoryCreatedMovement.setType(Movement.MovementType.CATEGORY_CREATED);
        categoryCreatedMovement.setDescription("Categoría creada");
        categoryCreatedMovement.setDateTime(LocalDateTime.now());
        
        AddStockCommand movementCommand = new AddStockCommand(categoryCreatedMovement);
        movementCommand.write(connection);
    }
    
    private void validateCategory(Connection connection) throws SQLException {
        String name = categoryToAdd.getName();
        if (name == null || name.isBlank()) {
            throw new SQLException("Ingresá un nombre para la categoría.");
        }

        String candidate = nameForComparison(name);
        try (Statement statement = connection.createStatement();
             ResultSet categories = statement.executeQuery("SELECT nombre FROM categoria")) {
            while (categories.next()) {
                String existing = categories.getString("nombre");
                if (candidate.equals(nameForComparison(existing))) {
                    throw new SQLException("Ya existe la categoría «" + existing + "».");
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
