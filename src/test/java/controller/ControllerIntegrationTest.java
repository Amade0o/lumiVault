package controller;

import database.DatabaseConnection;
import database.TestDatabaseConnection;
import model.Category;
import model.Product;
import model.Movement;
import model.factory.ProductFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ControllerIntegrationTest {

    private Controller controller;

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabaseConnection.resetDatabase();
        DatabaseConnection.setTestConnection(TestDatabaseConnection.getTestConnection());
        controller = new Controller();
    }

    @AfterEach
    void tearDown() throws SQLException {
        DatabaseConnection.clearTestConnection();
        TestDatabaseConnection.closeTestConnection();
    }

    @Test
    void shouldAddAndRetrieveCategory() throws SQLException {
        // Given
        Category category = new Category(0, "Electronics");

        // When
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        int categoryId = category.getId();
        List<Category> categories = controller.getAllCategories();

        // Then
        assertThat(categoryId).isGreaterThan(0);
        assertThat(categories).hasSize(1);
        assertThat(categories.get(0).getName()).isEqualTo("Electronics");
    }

    @Test
    void shouldRejectSpellingVariantsWithoutChangingCategoryOrHistory() throws SQLException {
        controller.executeCommand(CommandType.ADD_CATEGORY, new Category(0, "Iluminación LED"));
        int movements = controller.getAllMovements().size();

        for (String name : List.of("ILUMINACIÓN LED", "Iluminacion LED", " iluminación   led ")) {
            Category duplicate = new Category(0, name);
            assertThatThrownBy(() -> controller.executeCommand(CommandType.ADD_CATEGORY, duplicate))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("Iluminación LED");
        }
        assertThat(controller.getAllMovements()).hasSize(movements);
        controller.executeCommand(CommandType.ADD_CATEGORY, new Category(0, "Iluminación LED exterior"));
        assertThat(controller.getAllCategories()).extracting(Category::getName)
            .containsExactlyInAnyOrder("Iluminación LED", "Iluminación LED exterior");
    }

    @Test
    void renamesCategoryUsingTheSameRulesAsCreation() throws SQLException {
        Category original = new Category(0, "Iluminacion");
        controller.executeCommand(CommandType.ADD_CATEGORY, original);
        controller.executeCommand(CommandType.ADD_CATEGORY, new Category(0, "Otros"));
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("001", "Panel", 100, 150, 2, original));
        int movements = controller.getAllMovements().size();

        assertThatThrownBy(() -> controller.renameCategory(original.getId(), " OTROS "))
            .isInstanceOf(SQLException.class).hasMessageContaining("Otros");
        assertThatThrownBy(() -> controller.renameCategory(original.getId(), " "))
            .isInstanceOf(SQLException.class).hasMessageContaining("Ingresá un nombre");
        controller.renameCategory(original.getId(), " Iluminación ");

        Product saved = controller.findProductById("001").orElseThrow();
        assertThat(saved.getCategory().getId()).isEqualTo(original.getId());
        assertThat(saved.getCategory().getName()).isEqualTo("Iluminación");
        assertThat(saved.getSalePrice()).isEqualTo(150);
        assertThat(controller.getAllMovements()).hasSize(movements);
    }

    @Test
    void assignsAnExistingCategoryWithoutChangingProductDetailsOrHistory() throws SQLException {
        Category destination = new Category(0, "Otros");
        controller.executeCommand(CommandType.ADD_CATEGORY, destination);
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("001", "Panel", 100, 150, 2, destination));
        // Simula un producto legado con la categoría sin asignar.
        try (var statement = DatabaseConnection.getInstance().getConnection().createStatement()) {
            statement.executeUpdate("UPDATE producto SET id_categoria = NULL WHERE id_producto = '001'");
        }
        int movements = controller.getAllMovements().size();

        assertThatThrownBy(() -> controller.changeProductCategory("001", 999)).isInstanceOf(SQLException.class);
        assertThat(controller.findProductById("001").orElseThrow().getCategory()).isNull();
        assertThatThrownBy(() -> controller.changeProductCategory("999", destination.getId()))
            .isInstanceOf(SQLException.class);
        controller.changeProductCategory("001", destination.getId());

        Product saved = controller.findProductById("001").orElseThrow();
        assertThat(saved.getCategory().getId()).isEqualTo(destination.getId());
        assertThat(saved.getName()).isEqualTo("Panel");
        assertThat(saved.getSalePrice()).isEqualTo(150);
        assertThat(saved.getCostPrice()).isEqualTo(100);
        assertThat(saved.getStockQuantity()).isEqualTo(2);
        assertThat(controller.getAllMovements()).hasSize(movements);
    }

    @Test
    void shouldCountOnlyProductsInTheSelectedCategory() throws SQLException {
        Category lights = new Category(0, "Iluminación");
        Category other = new Category(0, "Otros");
        controller.executeCommand(CommandType.ADD_CATEGORY, lights);
        controller.executeCommand(CommandType.ADD_CATEGORY, other);
        assertThat(controller.countProductsInCategory(lights.getId())).isZero();

        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("01", "Foco", 0, 500, 0, lights));
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("02", "Led", 0, 600, 5, lights));
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("03", "Pila", 0, 300, 1, other));
        assertThat(controller.countProductsInCategory(lights.getId())).isEqualTo(2);
        assertThat(controller.countProductsInCategory(other.getId())).isOne();
    }

    @Test
    void shouldFindTheExactBarcodeIncludingLeadingZeros() throws SQLException {
        Category category = new Category(0, "Iluminación");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        Product lamp = new Product("00123", "Lámpara", 0, 1250.50, 0, category);
        Product bulb = new Product("123", "Bombita", 0, 650, 0, null);
        controller.executeCommand(CommandType.ADD_PRODUCT, lamp);
        controller.executeCommand(CommandType.ADD_PRODUCT, bulb);

        Product found = controller.findProductById("00123").orElseThrow();
        assertThat(found.getName()).isEqualTo("Lámpara");
        assertThat(found.getSalePrice()).isEqualTo(1250.50);
        assertThat(found.getCategory().getName()).isEqualTo("Iluminación");
        assertThat(controller.findProductById("123").orElseThrow().getName()).isEqualTo("Bombita");
        assertThat(controller.findProductById("0123")).isEmpty();
    }

    @Test
    void shouldAddAndRetrieveProduct() throws SQLException {
        // Given
        Category category = new Category(0, "Test Category");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        int categoryId = category.getId();
        category.setId(categoryId);

        Product product = ProductFactory.createProduct("Test Product", 10.0, 15.0, 5, category);
        product.setId("1234567890123"); // Set barcode ID

        // When
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
        String productId = product.getId();
        List<Product> products = controller.getAllProducts();

        // Then
        assertThat(productId).isNotNull();
        assertThat(products).hasSize(1);
        assertThat(products.get(0).getName()).isEqualTo("Test Product");
        assertThat(products.get(0).getCostPrice()).isEqualTo(10.0);
        assertThat(products.get(0).getSalePrice()).isEqualTo(15.0);
        assertThat(products.get(0).getStockQuantity()).isEqualTo(5);
    }

    @Test
    void shouldRemoveCategory() throws SQLException {
        // Given
        Category category = new Category(0, "To Remove");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        int categoryId = category.getId();

        // When
        controller.executeCommand(CommandType.REMOVE_CATEGORY, categoryId);
        boolean removed = true;
        List<Category> categories = controller.getAllCategories();

        // Then
        assertThat(removed).isTrue();
        assertThat(categories).isEmpty();
    }

    @Test
    void shouldRemoveProduct() throws SQLException {
        // Given
        Product product = ProductFactory.createProduct("To Remove", 10.0, 15.0, 5, null);
        product.setId("9876543210987"); // Set barcode ID
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
        String productId = product.getId();

        // When
        controller.executeCommand(CommandType.REMOVE_PRODUCT, productId);
        boolean removed = true;
        List<Product> products = controller.getAllProducts();

        // Then
        assertThat(removed).isTrue();
        assertThat(products).isEmpty();
    }

    @Test
    void shouldRecordStockMovement() throws SQLException {
        // Given
        Product product = ProductFactory.createProduct("Movement Test", 10.0, 15.0, 0, null);
        product.setId("5555555555555"); // Set barcode ID
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
        String productId = product.getId();

        Product movementProduct = new Product();
        movementProduct.setId(productId);
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(5);
        movement.setType(Movement.MovementType.STOCK_ENTRY);
        movement.setDateTime(null);

        // When
        controller.executeCommand(CommandType.ADD_STOCK, movement);
        List<Movement> movements = controller.getMovementsForProduct(productId);

        // Then
        assertThat(movements).isNotEmpty();
        assertThat(movements).hasSize(2); // PRODUCT_CREATED + STOCK_ENTRY
        // Find the STOCK_ENTRY movement
        Movement stockEntry = movements.stream()
            .filter(m -> m.getType() == Movement.MovementType.STOCK_ENTRY)
            .findFirst().orElseThrow();
        assertThat(stockEntry.getQuantity()).isEqualTo(5);
        assertThat(stockEntry.getType()).isEqualTo(Movement.MovementType.STOCK_ENTRY);
    }

    @Test
    void shouldRemoveStock() throws SQLException {
        // Given - Create product with initial stock
        Product product = ProductFactory.createProduct("Stock Test", 10.0, 15.0, 10, null);
        product.setId("6666666666666"); // Set barcode ID
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
        String productId = product.getId();

        // Create remove stock movement
        Product movementProduct = new Product();
        movementProduct.setId(productId);
        Movement movement = new Movement();
        movement.setProduct(movementProduct);
        movement.setQuantity(3);
        movement.setType(Movement.MovementType.STOCK_EXIT);
        movement.setDateTime(null);

        // When
        controller.executeCommand(CommandType.REMOVE_STOCK, movement);
        List<Movement> movements = controller.getMovementsForProduct(productId);
        List<Product> products = controller.getAllProducts();
        Product updatedProduct = products.stream()
            .filter(p -> p.getId().equals(productId))
            .findFirst().orElseThrow();

        // Then
        assertThat(movements).hasSize(3); // PRODUCT_CREATED + initial STOCK_ENTRY + STOCK_EXIT
        Movement stockExit = movements.stream()
            .filter(m -> m.getType() == Movement.MovementType.STOCK_EXIT)
            .findFirst().orElseThrow();
        assertThat(stockExit.getQuantity()).isEqualTo(3);
        assertThat(updatedProduct.getStockQuantity()).isEqualTo(7); // 10 - 3
    }

    @Test
    void shouldHandleMultipleCategories() throws SQLException {
        // Given
        Category cat1 = new Category(0, "Category 1");
        Category cat2 = new Category(0, "Category 2");
        Category cat3 = new Category(0, "Category 3");

        // When
        controller.executeCommand(CommandType.ADD_CATEGORY, cat1);
        controller.executeCommand(CommandType.ADD_CATEGORY, cat2);
        controller.executeCommand(CommandType.ADD_CATEGORY, cat3);
        List<Category> categories = controller.getAllCategories();

        // Then
        assertThat(categories).hasSize(3);
        assertThat(categories)
            .extracting(Category::getName)
            .containsExactlyInAnyOrder("Category 1", "Category 2", "Category 3");
    }

    @Test
    void shouldHandleMultipleProducts() throws SQLException {
        // Given
        Product prod1 = ProductFactory.createProduct("Product 1", 10.0, 15.0, 5, null);
        prod1.setId("1111111111111");
        Product prod2 = ProductFactory.createProduct("Product 2", 20.0, 25.0, 10, null);
        prod2.setId("2222222222222");
        Product prod3 = ProductFactory.createProduct("Product 3", 30.0, 35.0, 15, null);
        prod3.setId("3333333333333");

        // When
        controller.executeCommand(CommandType.ADD_PRODUCT, prod1);
        controller.executeCommand(CommandType.ADD_PRODUCT, prod2);
        controller.executeCommand(CommandType.ADD_PRODUCT, prod3);
        List<Product> products = controller.getAllProducts();

        // Then
        assertThat(products).hasSize(3);
        assertThat(products)
            .extracting(Product::getName)
            .containsExactlyInAnyOrder("Product 1", "Product 2", "Product 3");
    }

    @Test
    void shouldReturnEmptyListsWhenNoData() throws SQLException {
        // When
        List<Category> categories = controller.getAllCategories();
        List<Product> products = controller.getAllProducts();

        // Then
        assertThat(categories).isEmpty();
        assertThat(products).isEmpty();
    }

    @Test
    void shouldReturnEmptyMovementsForNonExistentProduct() throws SQLException {
        // When
        List<Movement> movements = controller.getMovementsForProduct("9999999999999");

        // Then
        assertThat(movements).isEmpty();
    }

    @Test
    void shouldHandleProductRemovalWithMovements() throws SQLException {
        // Given
        Product product = ProductFactory.createProduct("Product with movements", 10.0, 15.0, 10, null);
        product.setId("7777777777777"); // Set barcode ID
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
        String productId = product.getId();

        // Add some movements
        Product movementProduct = new Product();
        movementProduct.setId(productId);
        Movement movement1 = new Movement();
        movement1.setProduct(movementProduct);
        movement1.setQuantity(5);
        movement1.setType(Movement.MovementType.STOCK_ENTRY);
        movement1.setDateTime(null);
        
        Movement movement2 = new Movement();
        movement2.setProduct(movementProduct);
        movement2.setQuantity(3);
        movement2.setType(Movement.MovementType.STOCK_EXIT);
        movement2.setDateTime(null);

        controller.executeCommand(CommandType.ADD_STOCK, movement1);
        controller.executeCommand(CommandType.ADD_STOCK, movement2);

        // When
        controller.executeCommand(CommandType.REMOVE_PRODUCT, productId);
        boolean removed = true;
        List<Movement> movements = controller.getMovementsForProduct(productId);

        // Then
        assertThat(removed).isTrue();
        assertThat(movements).isEmpty(); // Movements should be deleted with product
    }

    @Test
    void shouldFailToRemoveNonExistentCategory() {
        // When/Then
        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_CATEGORY, 999))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("not found");
    }

    @Test
    void shouldFailToRemoveNonExistentProduct() {
        // When/Then
        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_PRODUCT, "9999999999999"))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("not found");
    }

    @Test
    void shouldPreserveAllProductsAndHistoryWhenCategoryRemovalIsRejected() throws SQLException {
        Category category = new Category(0, "Iluminación");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("001", "Foco", 0, 800, 0, category));
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("002", "Panel", 0, 1350, 0, category));
        int movements = controller.getAllMovements().size();

        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_CATEGORY, category.getId()))
            .isInstanceOf(SQLException.class);

        assertThat(controller.countProductsInCategory(category.getId())).isEqualTo(2);
        assertThat(controller.findProductById("001").orElseThrow().getSalePrice()).isEqualTo(800);
        assertThat(controller.findProductById("002").orElseThrow().getSalePrice()).isEqualTo(1350);
        assertThat(controller.getAllMovements()).hasSize(movements);
    }

    @Test
    void shouldUpdateProductPrices() throws SQLException {
        // Given - Create a category and product first
        Category category = new Category(0, "Price Test");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        category.setId(category.getId());

        Product product = ProductFactory.createProduct("Test Product", 10.0, 15.0, 5, category);
        product.setId("7777777777777");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        // Verify initial prices
        List<Product> products = controller.getAllProducts();
        assertThat(products.get(0).getCostPrice()).isEqualTo(10.0);
        assertThat(products.get(0).getSalePrice()).isEqualTo(15.0);

        // When - Update prices
        Product productToUpdate = new Product();
        productToUpdate.setId("7777777777777");
        double newCostPrice = 12.0;
        double newSalePrice = 20.0;
        controller.updatePrice(productToUpdate, newCostPrice, newSalePrice);

        // Then - Verify prices were updated
        products = controller.getAllProducts();
        assertThat(products).hasSize(1);
        assertThat(products.get(0).getCostPrice()).isEqualTo(12.0);
        assertThat(products.get(0).getSalePrice()).isEqualTo(20.0);

        // Verify movement was recorded
        List<Movement> movements = controller.getAllMovements();
        boolean hasPriceUpdateMovement = movements.stream()
            .anyMatch(m -> "PRICE_UPDATE".equals(m.getType().toString()));
        assertThat(hasPriceUpdateMovement).isTrue();
    }

    @Test
    void shouldFailToUpdatePriceForNonExistentProduct() {
        // Given
        Product product = new Product();
        product.setId("9999999999999");

        // When/Then
        assertThatThrownBy(() -> controller.updatePrice(product, 10.0, 15.0))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("no existe");
    }

    @Test
    void shouldFailToUpdatePriceWithNegativeCost() throws SQLException {
        // Given - Create a product first
        Category category = new Category(0, "Test");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        category.setId(category.getId());

        Product product = ProductFactory.createProduct("Test Product", 10.0, 15.0, 5, category);
        product.setId("6666666666666");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        // When/Then - Try to update with negative cost
        Product productToUpdate = new Product();
        productToUpdate.setId("6666666666666");

        assertThatThrownBy(() -> controller.updatePrice(productToUpdate, -5.0, 15.0))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("precio de costo no puede ser negativo");
    }

    @Test
    void updatesPurchasePriceWhenSalePriceIsStillPending() throws SQLException {
        Category category = new Category(0, "Iluminación");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        Product product = new Product("0001", "Panel", 100, 0, 3, category);
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        controller.updatePrice(product, 120.50, 0);

        Product saved = controller.findProductById("0001").orElseThrow();
        assertThat(saved.getCostPrice()).isEqualTo(120.50);
        assertThat(saved.getSalePrice()).isZero();
        assertThat(saved.getStockQuantity()).isEqualTo(3);
    }

    @Test
    void shouldFailToUpdatePriceWithSalePriceLowerThanCost() throws SQLException {
        // Given - Create a product first
        Category category = new Category(0, "Test");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        category.setId(category.getId());

        Product product = ProductFactory.createProduct("Test Product", 10.0, 15.0, 5, category);
        product.setId("5555555555555");
        controller.executeCommand(CommandType.ADD_PRODUCT, product);

        // When/Then - Try to update with sale price lower than cost
        Product productToUpdate = new Product();
        productToUpdate.setId("5555555555555");

        assertThatThrownBy(() -> controller.updatePrice(productToUpdate, 20.0, 15.0))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("precio de venta no puede ser menor que el precio de costo");
    }
}
