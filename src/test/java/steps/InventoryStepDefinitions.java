package steps;

import controller.CommandType;
import controller.Controller;
import database.DatabaseConnection;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import model.Category;
import model.Movement;
import model.Product;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class InventoryStepDefinitions {
    private final Controller controller = new Controller();
    private Connection connection;

    @Before
    public void openInventory() throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.createTablesIfNotExist(connection);
        DatabaseConnection.setTestConnection(connection);
    }

    @After
    public void closeInventory() throws SQLException {
        DatabaseConnection.clearTestConnection();
        if (connection != null) {
            connection.close();
        }
    }

    @Given("I create category {string}")
    public void createCategory(String name) throws SQLException {
        controller.executeCommand(CommandType.ADD_CATEGORY, new Category(0, name));
    }

    @Given("I add product {string} with barcode {string}, sale price {double}, and stock {int}")
    public void addProduct(String name, String barcode, double price, int stock) throws SQLException {
        Product product = new Product(barcode, name, 0, price, stock, null);
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
    }

    @Given("I add product {string} with barcode {string} to category {string}")
    public void addCategorizedProduct(String name, String barcode, String categoryName) throws SQLException {
        Category category = categoryNamed(categoryName);
        Product product = new Product(barcode, name, 0, 15, 0, category);
        controller.executeCommand(CommandType.ADD_PRODUCT, product);
    }

    @When("I set the sale price of barcode {string} to {double}")
    public void changePrice(String barcode, double price) throws SQLException {
        Product product = productWithBarcode(barcode);
        controller.updatePrice(product, 0.0, price);
    }

    @When("I remove product with barcode {string}")
    public void removeProduct(String barcode) throws SQLException {
        controller.executeCommand(CommandType.REMOVE_PRODUCT, barcode);
    }

    @When("I remove category {string}")
    public void removeCategory(String name) throws SQLException {
        controller.executeCommand(CommandType.REMOVE_CATEGORY, categoryNamed(name).getId());
    }

    @When("I record a stock {word} of {int} units for barcode {string}")
    public void recordStock(String direction, int quantity, String barcode) throws SQLException {
        Movement movement = new Movement();
        movement.setProduct(productWithBarcode(barcode));
        movement.setQuantity(quantity);
        switch (direction) {
            case "entry" -> {
                movement.setType(Movement.MovementType.STOCK_ENTRY);
                controller.executeCommand(CommandType.ADD_STOCK, movement);
            }
            case "exit" -> {
                movement.setType(Movement.MovementType.STOCK_EXIT);
                controller.executeCommand(CommandType.REMOVE_STOCK, movement);
            }
            default -> throw new IllegalArgumentException(direction);
        }
    }

    @Then("barcode {string} should identify {string} with sale price {double} and stock {int}")
    public void verifyProduct(String barcode, String name, double price, int stock) throws SQLException {
        Product product = productWithBarcode(barcode);
        assertThat(product.getName()).isEqualTo(name);
        assertThat(product.getSalePrice()).isEqualTo(price);
        assertThat(product.getStockQuantity()).isEqualTo(stock);
    }

    @Then("barcode {string} should belong to category {string}")
    public void verifyCategory(String barcode, String name) throws SQLException {
        Product product = productWithBarcode(barcode);
        Category expectedCategory = categoryNamed(name);
        assertThat(product.getCategory().getId()).isEqualTo(expectedCategory.getId());
    }

    @Then("barcode {string} should have no category")
    public void verifyNoCategory(String barcode) throws SQLException {
        assertThat(productWithBarcode(barcode).getCategory()).isNull();
    }

    @Then("barcode {string} should be absent from the catalog")
    public void verifyAbsentProduct(String barcode) throws SQLException {
        assertThat(controller.getAllProducts()).extracting(Product::getId).doesNotContain(barcode);
    }

    @Then("the category list should contain only {string}")
    public void verifyCategoryList(String name) throws SQLException {
        assertThat(controller.getAllCategories()).extracting(Category::getName).containsExactly(name);
    }

    @Then("the category list should be empty")
    public void verifyEmptyCategoryList() throws SQLException {
        assertThat(controller.getAllCategories()).isEmpty();
    }

    @Then("the catalog should contain {int} products")
    public void verifyProductCount(int count) throws SQLException {
        assertThat(controller.getAllProducts()).hasSize(count);
    }

    @Then("a second product with barcode {string} should be rejected")
    public void rejectDuplicateBarcode(String barcode) {
        assertThatThrownBy(() -> addProduct("Another product", barcode, 20, 0))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("already exists");
    }

    @Then("removing missing barcode {string} should fail")
    public void rejectMissingProduct(String barcode) {
        assertThatThrownBy(() -> removeProduct(barcode))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("not found");
    }

    @Then("removing missing category ID {int} should fail")
    public void rejectMissingCategory(int id) {
        assertThatThrownBy(() -> controller.executeCommand(CommandType.REMOVE_CATEGORY, id))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("not found");
    }

    @Then("a stock entry of {int} units for barcode {string} should be rejected")
    public void rejectInvalidQuantity(int quantity, String barcode) {
        assertThatThrownBy(() -> recordStock("entry", quantity, barcode))
            .isInstanceOf(SQLException.class)
            .hasMessageContaining("greater than zero");
    }

    @Then("the latest movement for barcode {string} should be {word} with quantity {int}")
    public void verifyLatestMovement(String barcode, String type, int quantity) throws SQLException {
        List<Movement> movements = controller.getMovementsForProduct(barcode);
        assertThat(movements).isNotEmpty();
        Movement movement = movements.getFirst();
        Movement.MovementType expectedType = Movement.MovementType.valueOf(type);
        assertThat(movement.getProduct().getId()).isEqualTo(barcode);
        assertThat(movement.getType()).isEqualTo(expectedType);
        assertThat(movement.getQuantity()).isEqualTo(quantity);
    }

    private Product productWithBarcode(String barcode) throws SQLException {
        for (Product product : controller.getAllProducts()) {
            if (barcode.equals(product.getId())) {
                return product;
            }
        }
        throw new AssertionError("Product not found: " + barcode);
    }

    private Category categoryNamed(String name) throws SQLException {
        for (Category category : controller.getAllCategories()) {
            if (name.equals(category.getName())) {
                return category;
            }
        }
        throw new AssertionError("Category not found: " + name);
    }
}
