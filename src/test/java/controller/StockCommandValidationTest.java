package controller;

import model.Movement;
import model.Product;
import model.factory.ProductFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Stock Command Validation Tests")
class StockCommandValidationTest implements InventoryTestDatabase {
    private final Controller controller = new Controller();

    // ==================== ADD_STOCK VALIDATION ====================

    @Test
    @DisplayName("Should reject stock movement with null product")
    void shouldRejectStockMovementWithNullProduct() {
        Movement movement = new Movement();
        movement.setProduct(null);
        movement.setQuantity(5);
        movement.setType(Movement.MovementType.STOCK_ENTRY);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.ADD_STOCK, movement))
            .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Should reject stock movement with zero quantity")
    void shouldRejectStockMovementWithZeroQuantity() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 0, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(0);
        movement.setType(Movement.MovementType.STOCK_ENTRY);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.ADD_STOCK, movement))
            .isInstanceOf(SQLException.class);
    }

    @Test
    @DisplayName("Should reject stock movement with negative quantity")
    void shouldRejectStockMovementWithNegativeQuantity() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 0, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(-5);
        movement.setType(Movement.MovementType.STOCK_ENTRY);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.ADD_STOCK, movement))
            .isInstanceOf(SQLException.class);
    }

    @Test
    @DisplayName("Should reject stock movement for non-existent product")
    void shouldRejectStockMovementForNonExistentProduct() {
        Product movementProduct = new Product();
        movementProduct.setId("NONEXIST999");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(5);
        movement.setType(Movement.MovementType.STOCK_ENTRY);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.ADD_STOCK, movement))
            .isInstanceOf(SQLException.class);
    }

    @Test
    @DisplayName("Should accept stock movement with large quantity")
    void shouldAcceptStockMovementWithLargeQuantity() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 0, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(999999);
        movement.setType(Movement.MovementType.STOCK_ENTRY);

        assertThatCode(() -> controller.executeCommand(CommandType.ADD_STOCK, movement))
            .doesNotThrowAnyException();
    }

    // ==================== REMOVE_STOCK VALIDATION ====================

    @Test
    @DisplayName("Should reject removing more stock than available")
    void shouldRejectRemovingMoreStockThanAvailable() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 5, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(10); // More than available
        movement.setType(Movement.MovementType.STOCK_EXIT);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_STOCK, movement))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("Insufficient stock");
    }

    @Test
    @DisplayName("Should accept removing exact stock amount")
    void shouldAcceptRemovingExactStockAmount() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 5, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(5); // Exact amount
        movement.setType(Movement.MovementType.STOCK_EXIT);

        assertThatCode(() -> controller.executeCommand(CommandType.REMOVE_STOCK, movement))
            .doesNotThrowAnyException();

        // Verify stock is zero
        List<Product> products = controller.getAllProducts();
        assertThat(products).hasSize(1);
        Product updatedProduct = products.getFirst();
        assertThat(updatedProduct.getId()).isEqualTo("TEST123");
        assertThat(updatedProduct.getStockQuantity()).isZero();
    }

    @Test
    @DisplayName("Should reject removing stock from product with zero stock")
    void shouldRejectRemovingStockFromZeroStock() throws SQLException {
        Product product = ProductFactory.createProduct("Test", 10.0, 15.0, 0, null);
        product.setId("TEST123");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        Product movementProduct = new Product();
        movementProduct.setId("TEST123");
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(1);
        movement.setType(Movement.MovementType.STOCK_EXIT);

        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_STOCK, movement))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("Insufficient stock");
    }
}
