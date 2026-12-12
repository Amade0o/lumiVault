package model.command;

import database.DatabaseConnection;
import model.Category;
import model.Movement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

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
        // Validate category data
        validateCategory();
        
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
    
    /**
     * Validates category data before insertion.
     * Throws SQLException for invalid data.
     */
    private void validateCategory() throws SQLException {
        if (categoryToAdd.getName() == null || categoryToAdd.getName().trim().isEmpty()) {
            throw new SQLException("Category name cannot be null or empty");
        }
        
        // Validate unique category name
        if (categoryNameExists(categoryToAdd.getName())) {
            throw new SQLException("Category name '" + categoryToAdd.getName() + "' already exists");
        }
    }
    
    /**
     * Checks if a category name already exists in the database.
     */
    private boolean categoryNameExists(String categoryName) throws SQLException {
        String checkNameSql = "SELECT COUNT(*) FROM categoria WHERE nombre = ?";
        Connection connection = DatabaseConnection.getInstance().getConnection();
        
        try (PreparedStatement statement = connection.prepareStatement(checkNameSql)) {
            statement.setString(1, categoryName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }
        return false;
    }
}
