package controller;

import model.Category;
import model.Product;
import model.SalePriceAdjustment.Preview;
import database.ProductHistory;
import model.Movement;
import model.command.*;
import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Main controller that coordinates commands and business logic.
 * Acts as the entry point for all inventory operations.
 * Commands modify state, queries are direct public methods.
 */
public class Controller {
    
    public Controller() {
    }
    
    // ==================== COMMAND EXECUTION ====================
    
    /**
     * Executes a command (user action that modifies state).
     * 
     * @param type The command type to execute
     * @param data The data for the command (Product, Category, ID, etc.)
     * @throws SQLException if a database error occurs
     * @throws IllegalArgumentException if the command type is not recognized
     */
    public void executeCommand(CommandType type, Object data) throws SQLException {
        Command command;
        
        switch (type) {
            case ADD_PRODUCT:
                command = new AddProductCommand((Product) data);
                break;
            case REMOVE_PRODUCT:
                command = new RemoveProductCommand((String) data);
                break;
            case ADD_CATEGORY:
                command = new AddCategoryCommand((Category) data);
                break;
            case REMOVE_CATEGORY:
                command = new RemoveCategoryCommand((Integer) data);
                break;
            case ADD_STOCK:
            case REMOVE_STOCK:
                command = new AddStockCommand((Movement) data);
                break;
            default:
                throw new IllegalArgumentException("Command type not recognized: " + type);
        }
        
        command.execute();
    }
    
    public void updatePrice(Product product, double newCostPrice, double newSalePrice) throws SQLException {
        UpdatePriceCommand command = new UpdatePriceCommand(product, newCostPrice, newSalePrice);
        command.execute();
    }

    public void updateSalePrice(Product product, double newSalePrice) throws SQLException {
        new UpdatePriceCommand(product, newSalePrice).execute();
    }

    public void updateCostPrice(Product product, double newCostPrice) throws SQLException {
        UpdatePriceCommand.costOnly(product, newCostPrice).execute();
    }

    public void updateSalePrices(Preview preview) throws SQLException {
        new UpdateSalePricesCommand(preview).execute();
    }

    // ==================== QUERY METHODS ====================
    
    private static final String SELECT_PRODUCTS_SQL = """
        SELECT p.id_producto, p.nombre, p.precio_costo, p.precio_venta,
               p.cantidad_stock, p.id_categoria, p.fecha_cambio_venta,
               c.nombre AS categoria_nombre, %s AS id_alta
        FROM producto p
        LEFT JOIN categoria c ON p.id_categoria = c.id_categoria
        """.formatted(ProductHistory.CREATION_ID_FOR_PRODUCT);

    /**
     * Gets all products from the inventory.
     * 
     * @return List of all products
     * @throws SQLException if a database error occurs
     */
    public List<Product> getAllProducts() throws SQLException {
        List<Product> products = new ArrayList<>();
        Connection connection = DatabaseConnection.getInstance().getConnection();
        
        try (PreparedStatement statement = connection.prepareStatement(SELECT_PRODUCTS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            
            while (resultSet.next()) {
                products.add(readProduct(resultSet));
            }
        }
        return products;
    }
    
    public Optional<Product> findProductById(String id) throws SQLException {
        String sql = SELECT_PRODUCTS_SQL + "WHERE p.id_producto = ?";
        Connection connection = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(readProduct(resultSet)) : Optional.empty();
            }
        }
    }

    private Product readProduct(ResultSet resultSet) throws SQLException {
        Product product = new Product();
        product.setId(resultSet.getString("id_producto"));
        product.setCreationMovementId(resultSet.getLong("id_alta"));
        product.setName(resultSet.getString("nombre"));
        product.setCostPrice(resultSet.getDouble("precio_costo"));
        product.setSalePrice(resultSet.getDouble("precio_venta"));
        String date = resultSet.getString("fecha_cambio_venta");
        if (date != null) {
            product.setSalePriceChangedOn(LocalDate.parse(date));
        }
        product.setStockQuantity(resultSet.getInt("cantidad_stock"));

        int categoryId = resultSet.getInt("id_categoria");
        if (!resultSet.wasNull()) {
            Category category = new Category();
            category.setId(categoryId);
            category.setName(resultSet.getString("categoria_nombre"));
            product.setCategory(category);
        }
        return product;
    }

    public List<Product> searchProducts(List<Product> allProducts, String searchTerm) {
        return filterProducts(allProducts, searchTerm, false);
    }

    public List<Product> searchProductsByNameOrCode(List<Product> allProducts, String searchTerm) {
        return filterProducts(allProducts, searchTerm.strip(), true);
    }

    private List<Product> filterProducts(List<Product> allProducts, String searchTerm, boolean includeCode) {
        String query = searchTerm.trim();
        String searchText = query.toLowerCase();
        if (searchText.isEmpty()) {
            return allProducts;
        }

        List<Product> results = new ArrayList<>();
        for (Product product : allProducts) {
            if (includeCode && product.getId().equals(query)) {
                return List.of(product);
            }
            String productName = product.getName().toLowerCase();
            if (productName.contains(searchText) || (includeCode && product.getId().startsWith(query))) {
                results.add(product);
            }
        }
        return results;
    }

    /**
     * Gets all categories.
     * 
     * @return List of all categories
     * @throws SQLException if a database error occurs
     */
    public List<Category> getAllCategories() throws SQLException {
        String selectAllCategoriesSql = """
            SELECT id_categoria, nombre
            FROM categoria
            """;
        
        List<Category> categories = new ArrayList<>();
        Connection connection = DatabaseConnection.getInstance().getConnection();
        
        try (PreparedStatement statement = connection.prepareStatement(selectAllCategoriesSql);
             ResultSet resultSet = statement.executeQuery()) {
            
            while (resultSet.next()) {
                Category category = new Category();
                category.setId(resultSet.getInt("id_categoria"));
                category.setName(resultSet.getString("nombre"));
                categories.add(category);
            }
        }
        return categories;
    }
    
    public void removeCategory(int categoryId, Integer destinationId) throws SQLException {
        new RemoveCategoryCommand(categoryId, destinationId).execute();
    }

    public void renameCategory(int categoryId, String name) throws SQLException {
        new RenameCategoryCommand(categoryId, name).execute();
    }

    public void changeProductCategory(String productId, int categoryId) throws SQLException {
        String sql = """
            UPDATE producto SET id_categoria = ?
            WHERE id_producto = ? AND EXISTS (SELECT 1 FROM categoria WHERE id_categoria = ?)
            """;
        Connection connection = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            statement.setString(2, productId);
            statement.setInt(3, categoryId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("El producto o la categoría ya no existen.");
            }
        }
    }

    public int countProductsInCategory(int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM producto WHERE id_categoria = ?";
        Connection connection = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    /**
     * Gets all stock movements for a specific product.
     * 
     * @param productId The product ID
     * @return List of movements for the product
     * @throws SQLException if a database error occurs
     */
    public List<Movement> getMovementsForProduct(String productId) throws SQLException {        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }        return MovementCommand.getMovementsForProduct(productId);
    }
    
    /**
     * Gets all stock movements in the system.
     * 
     * @return List of all movements
     * @throws SQLException if a database error occurs
     */
    public List<Movement> getAllMovements() throws SQLException {
        return MovementCommand.getAllMovements();
    }
}
