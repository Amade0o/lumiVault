package view.console;

import view.input.PriceInput;
import controller.Controller;
import controller.CommandType;
import model.factory.ProductFactory;
import database.DatabaseConnection;
import model.Category;
import model.Product;
import model.Movement;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based interactive application for testing LumiVault inventory system.
 * Provides a menu-driven interface to test all system functionalities.
 */
public class ConsoleApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static Controller controller;

    public static void main(String[] args) {
        System.out.println("=== LumiVault - Console Test Interface ===\n");

        try {
            // Initialize database connection
            DatabaseConnection.getInstance().getConnection();
            controller = new Controller();

            // Run interactive menu
            runInteractiveMenu();

        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Always close connection when done
            DatabaseConnection.getInstance().closeConnection();
            scanner.close();
        }
    }

    /**
     * Runs the interactive menu for testing the system.
     */
    private static void runInteractiveMenu() throws SQLException {
        boolean running = true;

        while (running) {
            printMenu();
            int choice = getIntInput("Enter your choice: ");

            switch (choice) {
                case 1:
                    addProduct();
                    break;
                case 2:
                    addCategory();
                    break;
                case 3:
                    listProducts();
                    break;
                case 4:
                    listCategories();
                    break;
                case 5:
                    removeProduct();
                    break;
                case 6:
                    removeCategory();
                    break;
                case 7:
                    recordStockMovement();
                    break;
                case 8:
                    viewStockMovements();
                    break;
                case 0:
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
                    break;
            }

            if (running) {
                System.out.println("\n" + "=".repeat(50));
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== LumiVault Menu ===");
        System.out.println("1. Add Product");
        System.out.println("2. Add Category");
        System.out.println("3. List All Products");
        System.out.println("4. List All Categories");
        System.out.println("5. Remove Product");
        System.out.println("6. Remove Category");
        System.out.println("7. Record Stock Movement");
        System.out.println("8. View Stock Movements for Product");
        System.out.println("0. Exit");
        System.out.println("========================");
    }

    private static void addProduct() {
        try {
            System.out.println("\n--- Add New Product ---");

            String productId = getStringInput("Product ID (barcode): ");
            String name = getStringInput("Product name: ");
            double costPrice = getDoubleInput("Cost price (e.g. 1250,50): ");
            double salePrice = getDoubleInput("Sale price (e.g. 1250,50): ");
            int stock = getIntInput("Initial stock: ");

            List<Category> categories = controller.getAllCategories();
            System.out.println("Available categories:");
            for (Category category : categories) {
                System.out.println(category.getId() + ". " + category.getName());
            }

            int categoryId = getIntInput("Category ID (0 for no category): ");
            Category category = null;
            if (categoryId != 0) {
                category = categories.stream()
                    .filter(candidate -> candidate.getId() == categoryId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown category ID: " + categoryId));
            }

            Product product = ProductFactory.createProduct(name, costPrice, salePrice, stock, category);
            product.setId(productId); // Set the barcode ID
            controller.executeCommand(CommandType.ADD_PRODUCT, product);

            System.out.println("✓ Product created successfully with ID: " + productId);

        } catch (Exception e) {
            System.out.println("Error adding product: " + e.getMessage());
        }
    }

    private static void addCategory() {
        try {
            System.out.println("\n--- Add New Category ---");

            String name = getStringInput("Category name: ");

            Category category = new Category(0, name);
            controller.executeCommand(CommandType.ADD_CATEGORY, category);

            System.out.println("✓ Category created successfully");

        } catch (Exception e) {
            System.out.println("Error adding category: " + e.getMessage());
        }
    }

    private static void listProducts() {
        try {
            System.out.println("\n--- All Products ---");

            List<Product> products = controller.getAllProducts();

            if (products.isEmpty()) {
                System.out.println("No products found.");
                return;
            }

            for (Product product : products) {
                System.out.printf("ID: %s | %s | Stock: %d | Price: $%.2f | Category: %s%n",
                    product.getId(),
                    product.getName(),
                    product.getStockQuantity(),
                    product.getSalePrice(),
                    product.getCategory() != null ? product.getCategory().getName() : "None");
            }

        } catch (Exception e) {
            System.out.println("Error listing products: " + e.getMessage());
        }
    }

    private static void listCategories() {
        try {
            System.out.println("\n--- All Categories ---");

            List<Category> categories = controller.getAllCategories();

            if (categories.isEmpty()) {
                System.out.println("No categories found.");
                return;
            }

            for (Category category : categories) {
                System.out.printf("ID: %d | %s%n",
                    category.getId(),
                    category.getName());
            }

        } catch (Exception e) {
            System.out.println("Error listing categories: " + e.getMessage());
        }
    }

    private static void removeProduct() {
        try {
            System.out.println("\n--- Remove Product ---");

            String id = getStringInput("Product ID (barcode) to remove: ");
            controller.executeCommand(CommandType.REMOVE_PRODUCT, id);

            System.out.println("✓ Product removed successfully.");

        } catch (Exception e) {
            System.out.println("Error removing product: " + e.getMessage());
        }
    }

    private static void removeCategory() {
        try {
            System.out.println("\n--- Remove Category ---");

            int id = getIntInput("Category ID to remove: ");
            controller.executeCommand(CommandType.REMOVE_CATEGORY, id);

            System.out.println("✓ Category removed successfully.");

        } catch (Exception e) {
            System.out.println("Error removing category: " + e.getMessage());
        }
    }

    private static void recordStockMovement() {
        try {
            System.out.println("\n--- Record Stock Movement ---");

            String productId = getStringInput("Product ID (barcode): ");
            int quantity = getIntInput("Quantity: ");
            String type = getStringInput("Type (ENTRY/EXIT): ").toUpperCase();

            Movement.MovementType movementType;
            try {
                movementType = Movement.MovementType.valueOf(type);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid type. Use ENTRY or EXIT.");
                return;
            }

            Product product = new Product();
            product.setId(productId);
            Movement movement = new Movement();
            movement.setProduct(product);
            movement.setQuantity(quantity);
            movement.setType(movementType);
            movement.setDescription("Stock movement from console");
            movement.setDateTime(null); // Will use current time
            
            CommandType commandType = movementType == Movement.MovementType.STOCK_ENTRY 
                ? CommandType.ADD_STOCK 
                : CommandType.REMOVE_STOCK;
            controller.executeCommand(commandType, movement);

            System.out.println("✓ Stock movement recorded successfully");

        } catch (Exception e) {
            System.out.println("Error recording stock movement: " + e.getMessage());
        }
    }

    private static void viewStockMovements() {
        try {
            System.out.println("\n--- Stock Movements for Product ---");

            String productId = getStringInput("Product ID (barcode): ");
            List<Movement> movements = controller.getMovementsForProduct(productId);

            if (movements.isEmpty()) {
                System.out.println("No movements found for this product.");
                return;
            }

            for (Movement movement : movements) {
                System.out.printf("ID: %d | Type: %s | Quantity: %d | Date: %s%n",
                    movement.getId(),
                    movement.getType(),
                    movement.getQuantity(),
                    movement.getDateTime());
            }

        } catch (Exception e) {
            System.out.println("Error viewing stock movements: " + e.getMessage());
        }
    }

    // Helper methods for input
    private static String getStringInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private static int getIntInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                int value = Integer.parseInt(scanner.nextLine().trim());
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private static double getDoubleInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return PriceInput.parse(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Enter a non-negative price with up to two decimals and no thousands separators (e.g. 1250,50).");
            }
        }
    }
}