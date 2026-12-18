    package view.desktop;

    import controller.Controller;
    import controller.CommandType;
    import database.DatabaseConnection;
    import javafx.application.Application;
    import javafx.application.Platform;
    import javafx.css.PseudoClass;
    import javafx.geometry.Insets;
    import javafx.geometry.Pos;
    import javafx.scene.Scene;
    import javafx.scene.control.*;
    import javafx.scene.layout.*;
    import javafx.scene.image.Image;
    import javafx.scene.image.ImageView;
    import javafx.stage.Stage;
    import javafx.animation.ScaleTransition;
    import javafx.util.Duration;
    import model.Category;
    import model.Product;
    import model.Movement;

    import java.sql.SQLException;
    import java.util.List;
    import java.io.InputStream;

    /**
     * JavaFX application for LumiVault inventory system.
     * Modern Material Design UI with professional aesthetics.
     */
    public class MainApp extends Application {

        // El comercio usa el catálogo para consultar precios. El acceso de stock queda oculto.
        private static final boolean SHOW_STOCK_MENU = false;

        private Controller controller;
        private TextArea outputArea;
        private BorderPane mainLayout;
        private ScrollPane dashboardView;
        private ScrollPane counterScroll;
        private CounterView counterView;
        private Button navigation;
        
        @Override
        public void start(Stage primaryStage) {
            try {
                // Initialize database connection
                DatabaseConnection.getInstance().getConnection();
                controller = new Controller();

                // Create main layout
                mainLayout = new BorderPane();
                mainLayout.getStyleClass().add("root");
                
                counterView = new CounterView(controller);
                StackPane counterContent = new StackPane(counterView);
                counterContent.getStyleClass().add("counter-content");
                counterContent.setAlignment(Pos.TOP_CENTER);
                counterScroll = scrollPage(counterContent);
                counterScroll.getStyleClass().add("counter-scroll");
                PseudoClass compact = PseudoClass.getPseudoClass("compact");
                counterScroll.viewportBoundsProperty().addListener((observable, previous, viewport) ->
                    counterContent.pseudoClassStateChanged(compact,
                        viewport.getWidth() < 560 || viewport.getHeight() < 460));

                mainLayout.setTop(createHeader());
                showCounter();

                // Create scene with CSS
                Scene scene = new Scene(mainLayout, 1100, 750);
                
                // Load CSS
                String css = getClass().getResource("/styles/app.css").toExternalForm();
                scene.getStylesheets().addAll(css, getClass().getResource("/styles/counter.css").toExternalForm(),
                    getClass().getResource("/styles/products.css").toExternalForm(),
                    getClass().getResource("/styles/catalog-table.css").toExternalForm());
                
                // Configure stage
                primaryStage.setTitle("LumiVault");
                primaryStage.setScene(scene);
                primaryStage.setMinWidth(400);
                primaryStage.setMinHeight(420);
                
                // Set application icon
                try {
                    InputStream iconStream = getClass().getResourceAsStream("/images/lumi-logo.png");
                    if (iconStream != null) {
                        Image icon = new Image(iconStream);
                        primaryStage.getIcons().add(icon);
                    }
                } catch (Exception e) {
                    System.out.println("Could not load icon: " + e.getMessage());
                }
                
                primaryStage.show();
                
                Platform.runLater(counterView::activate);

            } catch (SQLException e) {
                showError("Error de base de datos", "No se pudo conectar a la base de datos: " + e.getMessage());
                System.exit(1);
            }
        }

        @Override
        public void stop() {
            // Close database connection when app closes
            DatabaseConnection.getInstance().closeConnection();
        }

        public static void main(String[] args) {
            launch(args);
        }

        // ==================== PRIVATE METHODS ====================
        
        private VBox createHeader() {
            Label brand = new Label("LumiVault");
            brand.getStyleClass().add("app-brand");
            ImageView logo = new ImageView(getClass().getResource("/images/lumi-logo.png").toExternalForm());
            logo.setFitWidth(32);
            logo.setFitHeight(32);
            logo.setPreserveRatio(true);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            navigation = new Button();
            navigation.setId("app-navigation");
            navigation.getStyleClass().add("app-navigation");
            navigation.setOnAction(event -> {
                if (mainLayout.getCenter() == counterScroll) {
                    showAdministration();
                } else {
                    showCounter();
                }
            });

            HBox bar = new HBox(10, logo, brand, spacer, navigation);
            bar.setAlignment(Pos.CENTER_LEFT);
            bar.getStyleClass().add("app-bar");
            VBox header = new VBox(bar);
            String backupWarning = DatabaseConnection.getInstance().getBackupWarning();
            if (backupWarning != null) {
                Label warning = new Label(backupWarning);
                warning.setWrapText(true);
                warning.getStyleClass().add("app-warning");
                warning.setMaxWidth(Double.MAX_VALUE);
                header.getChildren().add(warning);
            }
            return header;
        }

        private ScrollPane scrollPage(javafx.scene.Node content) {
            ScrollPane scroll = new ScrollPane(content);
            scroll.setFitToWidth(true);
            return scroll;
        }

        private void showAdministration() {
            if (dashboardView == null) {
                dashboardView = scrollPage(createDashboard());
            }
            mainLayout.setCenter(dashboardView);
            navigation.setText("Volver al mostrador");
        }

        private void showCounter() {
            mainLayout.setCenter(counterScroll);
            navigation.setText("Administrar");
            counterScroll.setVvalue(0);
            counterView.activate();
        }

        /**
         * Creates the main dashboard with cards
         */
        private VBox createDashboard() {
            VBox dashboard = new VBox(24);
            dashboard.getStyleClass().add("container-main");
            dashboard.setPadding(new Insets(24));
            
            Label heading = new Label("Administración");
            heading.getStyleClass().add("products-heading");

            TilePane cards = createAdministrationCards();

            // Recent activity section
            VBox activitySection = createActivitySection();
            
            Label catalogLocation = new Label("Catálogo en uso: " + DatabaseConnection.getInstance().getActiveDatabase());
            catalogLocation.setWrapText(true);
            dashboard.getChildren().addAll(heading, cards, activitySection, catalogLocation);
            return dashboard;
        }
        
        private TilePane createAdministrationCards() {
            TilePane cards = cardTiles(310);
            cards.getChildren().addAll(
                createLargeActionCard("📦", "Gestión de Productos",
                    "Agregar productos y editar precios de venta", this::showProductManagement),
                createLargeActionCard("📁", "Gestión de Categorías",
                    "Crear y administrar categorías de productos", this::showCategoryManagement)
            );
            if (SHOW_STOCK_MENU) {
                cards.getChildren().add(createLargeActionCard("📊", "Movimientos de Stock",
                    "Registrar entradas y salidas", this::showStockManagement));
            }
            return cards;
        }

        private TilePane cardTiles(double width) {
            TilePane cards = new TilePane(16, 16);
            cards.setPrefTileWidth(width);
            cards.setAlignment(Pos.CENTER);
            return cards;
        }

        /**
         * Creates a large action card with bigger icon, title, description and action button
         * Used for primary action cards
         */
        private VBox createLargeActionCard(String icon, String title, String description, Runnable action) {
            VBox card = new VBox(12);
            card.setAlignment(Pos.TOP_LEFT);
            card.setPadding(new Insets(28));
            card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.12), 10, 0, 0, 2);");
            card.setMinHeight(260);
            card.setPrefHeight(280);
            card.setMaxHeight(300);
            card.setMaxWidth(Double.MAX_VALUE);
            
            // Icon - larger
            Label iconLabel = new Label(icon);
            iconLabel.setStyle("-fx-font-size: 52px;");
            
            // Title - larger
            Label titleLabel = new Label(title);
            titleLabel.setStyle("-fx-font-size: 21px; -fx-font-weight: 600; -fx-text-fill: #212121;");
            titleLabel.setWrapText(true);
            titleLabel.setMaxWidth(Double.MAX_VALUE);
            
            // Description - larger
            Label descLabel = new Label(description);
            descLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #757575;");
            descLabel.setWrapText(true);
            descLabel.setMaxWidth(Double.MAX_VALUE);
            descLabel.setPrefHeight(45);
            
            // Spacer
            Region spacer = new Region();
            VBox.setVgrow(spacer, Priority.ALWAYS);
            
            // Action button - larger
            Button actionBtn = new Button("Abrir");
            actionBtn.setStyle("-fx-background-color: #2D5016; -fx-text-fill: white; " +
                            "-fx-font-size: 16px; -fx-font-weight: 500; " +
                            "-fx-padding: 12px 24px; -fx-background-radius: 4px; " +
                            "-fx-cursor: hand;");
            actionBtn.setMaxWidth(Double.MAX_VALUE);
            actionBtn.setMinWidth(120);
            actionBtn.setOnAction(e -> action.run());
            
            // Hover effect for button
            actionBtn.setOnMouseEntered(e -> 
                actionBtn.setStyle("-fx-background-color: #3A6B1D; -fx-text-fill: white; " +
                                "-fx-font-size: 16px; -fx-font-weight: 500; " +
                                "-fx-padding: 12px 24px; -fx-background-radius: 4px; " +
                                "-fx-cursor: hand;"));
            actionBtn.setOnMouseExited(e -> 
                actionBtn.setStyle("-fx-background-color: #2D5016; -fx-text-fill: white; " +
                                "-fx-font-size: 16px; -fx-font-weight: 500; " +
                                "-fx-padding: 12px 24px; -fx-background-radius: 4px; " +
                                "-fx-cursor: hand;"));
            
            card.getChildren().addAll(iconLabel, titleLabel, descLabel, spacer, actionBtn);
            
            // Card hover effect
            card.setOnMouseEntered(e -> {
                card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.2), 14, 0, 0, 5); " +
                            "-fx-cursor: hand;");
            });
            card.setOnMouseExited(e -> {
                card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.12), 10, 0, 0, 2);");
            });
            
            return card;
        }
        
        /**
         * Creates the recent activity section
         */
        private VBox createActivitySection() {
            VBox section = new VBox(12);
            
            Label sectionTitle = new Label("Actividad Reciente");
            sectionTitle.getStyleClass().add("title-section");
            
            // Output area for messages
            outputArea = new TextArea();
            outputArea.setEditable(false);
            outputArea.setPrefRowCount(8);
            outputArea.setWrapText(true);
            outputArea.getStyleClass().add("text-area");
            
            Button clearBtn = new Button("Limpiar Actividad");
            clearBtn.getStyleClass().add("button-secondary");
            clearBtn.setOnAction(e -> outputArea.clear());
            
            HBox buttonBox = new HBox(clearBtn);
            buttonBox.setAlignment(Pos.CENTER_RIGHT);
            
            VBox activityCard = new VBox(12);
            activityCard.getStyleClass().add("card");
            activityCard.getChildren().addAll(outputArea, buttonBox);
            
            section.getChildren().addAll(sectionTitle, activityCard);
            return section;
        }

        
        /**
         * Applies hover animation to cards
         */
        private void applyHoverAnimation(javafx.scene.Node node, boolean isEntering) {
            ScaleTransition scale = new ScaleTransition(Duration.millis(200), node);
            if (isEntering) {
                scale.setToX(1.02);
                scale.setToY(1.02);
            } else {
                scale.setToX(1.0);
                scale.setToY(1.0);
            }
            scale.play();
        }
        
        /**
         * Applies click animation to buttons
         */
        private void applyClickAnimation(javafx.scene.Node node) {
            ScaleTransition scale = new ScaleTransition(Duration.millis(100), node);
            scale.setToX(0.95);
            scale.setToY(0.95);
            scale.setAutoReverse(true);
            scale.setCycleCount(2);
            scale.play();
        }
        
        // ========== Action Handlers ==========
        
        private void showCategoryManagement() {
            showCategoryManagement(null);
        }

        private void showCategoryManagement(Integer selectedId) {
            CategoriesView categories = new CategoriesView(controller, this::showAdministration,
                this::showCategoryProducts, activity -> appendOutput("✓ " + activity));
            mainLayout.setCenter(categories);
            categories.open(selectedId);
        }

        private void showCategoryProducts(Category category) {
            ProductsView products = new ProductsView(controller, () -> showCategoryManagement(category.getId()),
                activity -> appendOutput("✓ " + activity));
            products.limitToCategory(category);
            mainLayout.setCenter(products);
            products.open();
        }

        private void showProductManagement() {
            ProductsView products = new ProductsView(controller, this::showAdministration,
                activity -> appendOutput("✓ " + activity));
            mainLayout.setCenter(products);
            products.open();
        }

        private void showStockManagement() {
            ButtonType entry = new ButtonType("Registrar entrada");
            ButtonType exit = new ButtonType("Registrar salida");
            Alert menu = new Alert(Alert.AlertType.NONE, "Elegí el tipo de movimiento.",
                entry, exit, ButtonType.CANCEL);
            menu.setTitle("Movimientos de stock");
            menu.setHeaderText("Movimientos de stock");
            menu.showAndWait().ifPresent(choice -> {
                if (choice == entry || choice == exit) {
                    recordStockMovement(choice == entry);
                }
            });
        }

        private void showSettings() {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Configuración");
            alert.setHeaderText("Configuración del Sistema");
            alert.setContentText("Funcionalidad de configuración próximamente disponible.\n\n" +
                "Base de datos: SQLite\n" +
                "Versión: 1.0.0\n" +
                "UI: Material Design");
            alert.showAndWait();
        }
        
        private void recordStockMovement(boolean entry) {
            String title = entry ? "Registrar entrada" : "Registrar salida";
            String productId = getProductIdWithNameSearch(title, title, "Código de barras del producto");
            if (productId == null || productId.isBlank()) {
                return;
            }

            TextInputDialog quantityDialog = new TextInputDialog("1");
            quantityDialog.setTitle(title);
            quantityDialog.setHeaderText(title);
            quantityDialog.setContentText("Cantidad de unidades:");
            quantityDialog.showAndWait().ifPresent(text -> {
                try {
                    int quantity = Integer.parseInt(text.strip());
                    Product product = new Product();
                    product.setId(productId.strip());

                    Movement movement = new Movement();
                    movement.setProduct(product);
                    movement.setQuantity(quantity);
                    movement.setType(entry ? Movement.MovementType.STOCK_ENTRY : Movement.MovementType.STOCK_EXIT);
                    movement.setDescription(entry ? "Entrada de stock desde interfaz" : "Salida de stock desde interfaz");
                    controller.executeCommand(entry ? CommandType.ADD_STOCK : CommandType.REMOVE_STOCK, movement);
                    appendOutput("✓ " + title + ": " + quantity + " unidades para " + product.getId());
                } catch (NumberFormatException failure) {
                    showError("Cantidad inválida", "Ingresá un número entero de unidades.");
                } catch (SQLException failure) {
                    showError("Error de stock", "No se pudo guardar el movimiento. " + failure.getMessage());
                }
            });
        }

        private void appendOutput(String text) {
            outputArea.appendText(text + "\n");
        }

        private void showError(String title, String message) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.getDialogPane().setMinWidth(700);
            alert.getDialogPane().setMinHeight(300);
            alert.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
            alert.showAndWait();
        }
        
        private void showInfo(String title, String message) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.getDialogPane().setMinWidth(700);
            alert.getDialogPane().setMinHeight(300);
            alert.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
            alert.showAndWait();
        }
        
        /**
         * Shows a custom dialog to get product ID with option to search by name.
         * Returns the selected product ID or null if cancelled.
         */
        private String getProductIdWithNameSearch(String title, String header, String message) {
            // Create custom dialog
            Dialog<String> dialog = new Dialog<>();
            dialog.setTitle(title);
            dialog.setHeaderText(header);
            
            // Create content
            VBox content = new VBox(10);
            content.setPadding(new Insets(20));
            
            Label label = new Label(message);
            label.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            TextField idField = new TextField();
            idField.setPromptText("Ingresa el ID del producto...");
            idField.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");
            
            content.getChildren().addAll(label, idField);
            
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setMinWidth(750);
            dialog.getDialogPane().setMinHeight(320);
            dialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
            
            // Add OK button
            ButtonType okButtonType = new ButtonType("OK", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);
            
            // Add "Search by name" button
            Button searchByNameBtn = new Button("🔍 No tengo el ID - Buscar por nombre");
            searchByNameBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; " +
                                    "-fx-font-size: 11px; -fx-padding: 5 10 5 10; " +
                                    "-fx-background-radius: 3;");
            searchByNameBtn.setOnAction(e -> {
                dialog.setResult("SEARCH_BY_NAME"); // Special marker
                dialog.close();
            });
            
            content.getChildren().add(searchByNameBtn);
            
            // Focus on text field
            javafx.application.Platform.runLater(() -> idField.requestFocus());
            
            // Convert result
            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == okButtonType) {
                    return idField.getText();
                }
                return null;
            });
            
            // Show dialog and handle result
            java.util.Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                String value = result.get();
                if ("SEARCH_BY_NAME".equals(value)) {
                    // User wants to search by name
                    return searchProductByNameDialog();
                }
                return value;
            }
            return null;
        }
        
        /**
         * Shows a dialog to search products by name and select one.
         * Returns the selected product ID or null if cancelled.
         */
        private String searchProductByNameDialog() {
            try {
                // Get all products
                List<Product> allProducts = controller.getAllProducts();
                if (allProducts.isEmpty()) {
                    showInfo("Sin Productos", "No hay productos registrados en el sistema.");
                    return null;
                }
                
                // Create search dialog
                Dialog<Product> dialog = new Dialog<>();
                dialog.setTitle("Buscar por Nombre");
                dialog.setHeaderText("Busca y selecciona un producto");
                
                VBox content = new VBox(10);
                content.setPadding(new Insets(20));
                
                // Search field
                TextField searchField = new TextField();
                searchField.setPromptText("Escribe para buscar por nombre...");
                searchField.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-pref-height: 50px;");
                
                // TableView for results
                TableView<Product> table = new TableView<>();
                table.setPrefHeight(450);
                table.setPrefWidth(1000);
                table.getStyleClass().add("catalog-table");
                
                // Define columns
                TableColumn<Product, String> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getId()));
                idCol.setPrefWidth(150);
                
                TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
                nameCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));
                nameCol.setPrefWidth(320);
                
                TableColumn<Product, Integer> stockCol = new TableColumn<>("Stock");
                stockCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getStockQuantity()).asObject());
                stockCol.setPrefWidth(100);
                
                TableColumn<Product, String> priceCol = new TableColumn<>("Precio Venta");
                priceCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        String.format("$%.2f", cellData.getValue().getSalePrice())));
                priceCol.setPrefWidth(150);
                priceCol.getStyleClass().add("products-price-column");
                
                TableColumn<Product, String> categoryCol = new TableColumn<>("Categoría");
                categoryCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getCategory() != null ? 
                            cellData.getValue().getCategory().getName() : "Sin categoría"));
                categoryCol.setPrefWidth(200);
                
                table.getColumns().addAll(idCol, nameCol, stockCol, priceCol, categoryCol);
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
                
                // Initialize with all products
                javafx.collections.ObservableList<Product> products = 
                    javafx.collections.FXCollections.observableArrayList(allProducts);
                table.setItems(products);
                
                // Filter on search
                searchField.textProperty().addListener((observable, oldValue, newValue) -> {
                    List<Product> filtered = controller.searchProducts(allProducts, newValue);
                    products.setAll(filtered);
                });
                
                Label searchLabel = new Label("🔍 Buscar:");
                searchLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
                
                Label resultLabel = new Label("Total: " + allProducts.size() + " productos");
                resultLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #333;");
                
                content.getChildren().addAll(
                    searchLabel,
                    searchField,
                    resultLabel,
                    table
                );
                
                dialog.getDialogPane().getStylesheets().add(
                    getClass().getResource("/styles/catalog-table.css").toExternalForm());
                dialog.getDialogPane().setContent(content);
                
                // Add buttons
                ButtonType selectButtonType = new ButtonType("Seleccionar", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
                dialog.getDialogPane().getButtonTypes().addAll(selectButtonType, ButtonType.CANCEL);
                
                // Enable/disable select button based on selection
                javafx.scene.Node selectButton = dialog.getDialogPane().lookupButton(selectButtonType);
                selectButton.setDisable(true);
                
                table.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
                    selectButton.setDisable(newSelection == null);
                });
                
                // Focus on search field
                javafx.application.Platform.runLater(() -> searchField.requestFocus());
                
                // Result converter
                dialog.setResultConverter(dialogButton -> {
                    if (dialogButton == selectButtonType) {
                        return table.getSelectionModel().getSelectedItem();
                    }
                    return null;
                });
                
                // Show and get result
                java.util.Optional<Product> result = dialog.showAndWait();
                if (result.isPresent()) {
                    return result.get().getId();
                }
                
            } catch (SQLException e) {
                showError("Error", "Error al buscar productos: " + e.getMessage());
            }
            return null;
        }
    }
