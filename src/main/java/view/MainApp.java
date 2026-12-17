    package view;

    import controller.Controller;
    import controller.CommandType;
    import model.factory.ProductFactory;
    import database.DatabaseConnection;
    import javafx.application.Application;
    import javafx.geometry.Insets;
    import javafx.geometry.Pos;
    import javafx.scene.Scene;
    import javafx.scene.control.*;
    import javafx.scene.layout.*;
    import javafx.scene.image.Image;
    import javafx.scene.image.ImageView;
    import javafx.stage.Stage;
    import javafx.animation.FadeTransition;
    import javafx.animation.ScaleTransition;
    import javafx.util.Duration;
    import model.Category;
    import model.Product;
    import model.Movement;

    import java.sql.SQLException;
    import java.util.List;
    import java.util.Optional;
    import java.io.InputStream;

    /**
     * JavaFX application for LumiVault inventory system.
     * Modern Material Design UI with professional aesthetics.
     */
    public class MainApp extends Application {

        private Controller controller;
        private TextArea outputArea;
        private BorderPane mainLayout;
        private VBox dashboardView;
        
        // Metric cards labels
        private Label totalProductsValue;
        private Label totalStockValue;
        private Label totalValueValue;
        private Label totalCategoriesValue;

        @Override
        public void start(Stage primaryStage) {
            try {
                // Initialize database connection
                DatabaseConnection.getInstance().getConnection();
                controller = new Controller();

                // Create main layout
                mainLayout = new BorderPane();
                mainLayout.getStyleClass().add("root");
                
                // Create header
                VBox header = createHeader();
                mainLayout.setTop(header);
                
                // Create dashboard view
                dashboardView = createDashboard();
                ScrollPane scrollPane = new ScrollPane(dashboardView);
                scrollPane.setFitToWidth(true);
                scrollPane.getStyleClass().add("scroll-pane");
                mainLayout.setCenter(scrollPane);

                // Create scene with CSS
                Scene scene = new Scene(mainLayout, 1100, 750);
                
                // Load CSS
                String css = getClass().getResource("/styles/app.css").toExternalForm();
                scene.getStylesheets().add(css);
                
                // Configure stage
                primaryStage.setTitle("LumiVault - Sistema de Inventario");
                primaryStage.setScene(scene);
                primaryStage.setMinWidth(900);
                primaryStage.setMinHeight(650);
                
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
                
                // Apply entrance animation
                applyEntranceAnimation(dashboardView);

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
        
        /**
         * Creates the header with logo and title
         */
        private VBox createHeader() {
            VBox header = new VBox(12);
            header.setAlignment(Pos.CENTER);
            header.setStyle("-fx-background-color: white; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.08), 4, 0, 0, 2);");
            header.setPadding(new Insets(30, 24, 30, 24));
            
            // Logo and title container
            HBox logoContainer = new HBox(20);
            logoContainer.setAlignment(Pos.CENTER);
            
            // Load lumi logo
            try {
                InputStream logoStream = getClass().getResourceAsStream("/images/lumi-logo.png");
                if (logoStream != null) {
                    Image logo = new Image(logoStream);
                    ImageView logoView = new ImageView(logo);
                    logoView.setFitWidth(64);
                    logoView.setFitHeight(64);
                    logoView.setPreserveRatio(true);
                    logoContainer.getChildren().add(logoView);
                } else {
                    System.out.println("Logo resource not found: /images/lumi-logo.png");
                }
            } catch (Exception e) {
                System.out.println("Could not load logo: " + e.getMessage());
            }
            
            // Title
            Label titleLabel = new Label("LumiVault");
            titleLabel.setStyle("-fx-font-size: 36px; -fx-font-weight: 600; -fx-text-fill: #212121;");
            logoContainer.getChildren().add(titleLabel);
            
            // Subtitle
            Label subtitleLabel = new Label("Sistema de Gestión de Inventario");
            subtitleLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #757575; -fx-alignment: center;");
            subtitleLabel.setAlignment(Pos.CENTER);
            
            header.getChildren().addAll(logoContainer, subtitleLabel);
            return header;
        }
        
        /**
         * Creates the main dashboard with cards
         */
        private VBox createDashboard() {
            VBox dashboard = new VBox(24);
            dashboard.getStyleClass().add("container-main");
            dashboard.setPadding(new Insets(24));
            
            // Statistics section
            VBox statsSection = createStatisticsSection();
            
            // Primary action cards section
            Label primaryActionsTitle = new Label("Acciones Principales");
            primaryActionsTitle.getStyleClass().add("title-section");
            primaryActionsTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: 600; -fx-text-fill: #212121; " +
                                        "-fx-alignment: center; -fx-padding: 16px 0 8px 0;");
            primaryActionsTitle.setMaxWidth(Double.MAX_VALUE);
            primaryActionsTitle.setAlignment(Pos.CENTER);
            
            GridPane primaryCardGrid = createPrimaryActionCards();
            
            // Secondary action cards section
            Label secondaryActionsTitle = new Label("Otras Acciones");
            secondaryActionsTitle.getStyleClass().add("title-section");
            secondaryActionsTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: 600; -fx-text-fill: #212121; " +
                                        "-fx-alignment: center; -fx-padding: 16px 0 8px 0;");
            secondaryActionsTitle.setMaxWidth(Double.MAX_VALUE);
            secondaryActionsTitle.setAlignment(Pos.CENTER);
            
            GridPane secondaryCardGrid = createSecondaryActionCards();
            
            // Recent activity section
            VBox activitySection = createActivitySection();
            
            String backupWarning = DatabaseConnection.getInstance().getBackupWarning();
            if (backupWarning != null) {
                Label warning = new Label(backupWarning);
                warning.setWrapText(true);
                warning.setStyle("-fx-font-weight: bold; -fx-text-fill: #991b1b;");
                dashboard.getChildren().add(warning);
            }

            dashboard.getChildren().addAll(statsSection, primaryActionsTitle, primaryCardGrid, 
                                        secondaryActionsTitle, secondaryCardGrid, activitySection,
                                        new Label("Catálogo en uso: " + DatabaseConnection.getInstance().getActiveDatabase()));
            return dashboard;
        }
        
        /**
         * Creates statistics section with metric cards
         */
        private VBox createStatisticsSection() {
            VBox section = new VBox(16);
            
            Label sectionTitle = new Label("Resumen del Inventario");
            sectionTitle.getStyleClass().add("title-section");
            sectionTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: 600; -fx-text-fill: #212121; " +
                                "-fx-alignment: center; -fx-padding: 0px 0 8px 0;");
            sectionTitle.setMaxWidth(Double.MAX_VALUE);
            sectionTitle.setAlignment(Pos.CENTER);
            
            // Create metrics container with 4 cards in a row
            HBox metricsContainer = new HBox(16);
            metricsContainer.setAlignment(Pos.CENTER);
            metricsContainer.setPadding(new Insets(0));
            
            // Create 4 metric cards
            VBox totalProductsCard = createMetricCard("TOTAL PRODUCTOS", "0", "#212121");
            totalProductsValue = (Label) totalProductsCard.getChildren().get(1);
            
            VBox totalStockCard = createMetricCard("STOCK TOTAL", "0", "#2D5016");
            totalStockValue = (Label) totalStockCard.getChildren().get(1);
            
            VBox totalValueCard = createMetricCard("VALOR TOTAL", "$0.00", "#1976D2");
            totalValueValue = (Label) totalValueCard.getChildren().get(1);
            
            VBox totalCategoriesCard = createMetricCard("CATEGORÍAS", "0", "#F57C00");
            totalCategoriesValue = (Label) totalCategoriesCard.getChildren().get(1);
            
            metricsContainer.getChildren().addAll(
                totalProductsCard, totalStockCard, totalValueCard, totalCategoriesCard
            );
            
            // Set equal growth for all cards
            HBox.setHgrow(totalProductsCard, Priority.ALWAYS);
            HBox.setHgrow(totalStockCard, Priority.ALWAYS);
            HBox.setHgrow(totalValueCard, Priority.ALWAYS);
            HBox.setHgrow(totalCategoriesCard, Priority.ALWAYS);
            
            section.getChildren().addAll(sectionTitle, metricsContainer);
            
            // Update metrics with actual data
            updateAllCharts();
            
            return section;
        }
        
        /**
         * Creates a single metric card with title, value, and color
         */
        private VBox createMetricCard(String title, String value, String color) {
            VBox card = new VBox(12);
            card.setAlignment(Pos.CENTER);
            card.setPadding(new Insets(20));
            card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.12), 10, 0, 0, 2);");
            card.setMinHeight(140);
            card.setPrefHeight(160);
            card.setMaxWidth(Double.MAX_VALUE);
            
            // Title label
            Label titleLabel = new Label(title);
            titleLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #757575; " +
                              "-fx-text-alignment: center;");
            titleLabel.setMaxWidth(Double.MAX_VALUE);
            titleLabel.setAlignment(Pos.CENTER);
            
            // Value label
            Label valueLabel = new Label(value);
            valueLabel.setStyle("-fx-font-size: 32px; -fx-font-weight: 700; -fx-text-fill: " + color + ";");
            valueLabel.setMaxWidth(Double.MAX_VALUE);
            valueLabel.setAlignment(Pos.CENTER);
            valueLabel.setWrapText(true);
            VBox.setVgrow(valueLabel, Priority.ALWAYS);
            
            card.getChildren().addAll(titleLabel, valueLabel);
            
            return card;
        }

        
        /**
         * Updates the summary dashboard with current metrics
         */
        private void updateSummaryDashboard() {
            try {
                List<Product> products = controller.getAllProducts();
                List<Category> categories = controller.getAllCategories();
                
                // Calculate metrics
                int totalProducts = products.size();
                int totalStock = products.stream()
                    .mapToInt(Product::getStockQuantity)
                    .sum();
                double totalValue = products.stream()
                    .mapToDouble(p -> p.getStockQuantity() * p.getSalePrice())
                    .sum();
                int totalCategories = categories.size();
                
                // Update labels
                totalProductsValue.setText(String.valueOf(totalProducts));
                totalStockValue.setText(String.valueOf(totalStock));
                totalValueValue.setText(String.format("$%.2f", totalValue));
                totalCategoriesValue.setText(String.valueOf(totalCategories));
                
            } catch (SQLException e) {
                System.out.println("Error updating summary dashboard: " + e.getMessage());
            }
        }
        
        /**
         * Wraps a node in a card container
         */
        private VBox wrapInCard(javafx.scene.Node node, String title) {
            VBox card = new VBox(12);
            card.getStyleClass().add("card");
            card.setPadding(new Insets(20));
            
            if (title != null && !title.isEmpty()) {
                Label cardTitle = new Label(title);
                cardTitle.getStyleClass().add("title-section");
                cardTitle.setStyle("-fx-font-size: 16px;");
                card.getChildren().add(cardTitle);
            }
            
            card.getChildren().add(node);
            VBox.setVgrow(node, Priority.ALWAYS);
            
            return card;
        }
        
        /**
         * Creates the grid of primary action cards
         */
        private GridPane createPrimaryActionCards() {
            GridPane grid = new GridPane();
            grid.setHgap(24);
            grid.setVgap(16);
            grid.setPadding(new Insets(8));
            grid.setAlignment(Pos.CENTER);
            
            // Configure columns with larger width for 2 main cards
            for (int i = 0; i < 2; i++) {
                ColumnConstraints col = new ColumnConstraints();
                col.setMinWidth(400);
                col.setPrefWidth(480);
                col.setMaxWidth(550);
                col.setHgrow(Priority.SOMETIMES);
                grid.getColumnConstraints().add(col);
            }
            
            // Configure row with fixed height
            RowConstraints row = new RowConstraints();
            row.setMinHeight(260);
            row.setPrefHeight(280);
            row.setMaxHeight(300);
            row.setVgrow(Priority.NEVER);
            grid.getRowConstraints().add(row);
            
            // Create primary action cards - only 2 main actions with larger size
            VBox productCard = createLargeActionCard("📦", "Gestión de Productos", 
                "Agregar y editar productos del inventario",
                () -> showProductManagement());
            
            VBox searchCard = createLargeActionCard("🔍", "Buscar Productos", 
                "Buscar y filtrar productos existentes",
                () -> showSearch());
            
            // Add cards to grid
            grid.add(productCard, 0, 0);
            grid.add(searchCard, 1, 0);
            
            return grid;
        }
        
        /**
         * Creates the grid of secondary action cards
         */
        private GridPane createSecondaryActionCards() {
            GridPane grid = new GridPane();
            grid.setHgap(16);
            grid.setVgap(16);
            grid.setPadding(new Insets(8));
            grid.setAlignment(Pos.CENTER);
            
            // Configure columns with fixed width to avoid overlap
            for (int i = 0; i < 3; i++) {
                ColumnConstraints col = new ColumnConstraints();
                col.setMinWidth(320);
                col.setPrefWidth(340);
                col.setMaxWidth(400);
                col.setHgrow(Priority.SOMETIMES);
                grid.getColumnConstraints().add(col);
            }
            
            // Configure row with fixed height
            RowConstraints row = new RowConstraints();
            row.setMinHeight(200);
            row.setPrefHeight(200);
            row.setMaxHeight(200);
            row.setVgrow(Priority.NEVER);
            grid.getRowConstraints().add(row);
            
            // Create secondary action cards
            VBox stockCard = createActionCard("📊", "Movimientos de Stock", 
                "Registrar entradas y salidas de inventario",
                () -> showStockManagement());
            
            VBox reportsCard = createActionCard("📈", "Actualizar gráficos", 
                "Actualizar los gráficos con datos recientes",
                () -> showReports());
            
            VBox categoryCard = createActionCard("📁", "Gestión de Categorías", 
                "Crear y administrar categorías de productos",
                () -> showCategoryManagement());
            
            // Add cards to grid
            grid.add(stockCard, 0, 0);
            grid.add(reportsCard, 1, 0);
            grid.add(categoryCard, 2, 0);
            
            return grid;
        }
        
        /**
         * Creates an action card with icon, title, description and action
         */
        private VBox createActionCard(String icon, String title, String description, Runnable action) {
            VBox card = new VBox(8);
            card.setAlignment(Pos.TOP_LEFT);
            card.setPadding(new Insets(20));
            card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.12), 10, 0, 0, 2);");
            card.setMinHeight(200);
            card.setPrefHeight(200);
            card.setMaxHeight(200);
            card.setMaxWidth(Double.MAX_VALUE);
            
            // Icon
            Label iconLabel = new Label(icon);
            iconLabel.setStyle("-fx-font-size: 40px;");
            
            // Title
            Label titleLabel = new Label(title);
            titleLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: 600; -fx-text-fill: #212121;");
            titleLabel.setWrapText(true);
            titleLabel.setMaxWidth(Double.MAX_VALUE);
            
            // Description
            Label descLabel = new Label(description);
            descLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #757575;");
            descLabel.setWrapText(true);
            descLabel.setMaxWidth(Double.MAX_VALUE);
            descLabel.setPrefHeight(40);
            
            // Spacer
            Region spacer = new Region();
            VBox.setVgrow(spacer, Priority.ALWAYS);
            
            // Action button inside the card
            Button actionBtn = new Button("Abrir");
            actionBtn.setStyle("-fx-background-color: #2D5016; -fx-text-fill: white; " +
                            "-fx-font-size: 14px; -fx-font-weight: 500; " +
                            "-fx-padding: 10px 20px; -fx-background-radius: 4px; " +
                            "-fx-cursor: hand;");
            actionBtn.setMaxWidth(Double.MAX_VALUE);
            actionBtn.setMinWidth(100);
            actionBtn.setOnAction(e -> action.run());
            
            // Hover effect for button
            actionBtn.setOnMouseEntered(e -> 
                actionBtn.setStyle("-fx-background-color: #3A6B1D; -fx-text-fill: white; " +
                                "-fx-font-size: 14px; -fx-font-weight: 500; " +
                                "-fx-padding: 10px 20px; -fx-background-radius: 4px; " +
                                "-fx-cursor: hand;"));
            actionBtn.setOnMouseExited(e -> 
                actionBtn.setStyle("-fx-background-color: #2D5016; -fx-text-fill: white; " +
                                "-fx-font-size: 14px; -fx-font-weight: 500; " +
                                "-fx-padding: 10px 20px; -fx-background-radius: 4px; " +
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
         * Applies smooth entrance animation
         */
        private void applyEntranceAnimation(javafx.scene.Node node) {
            FadeTransition fade = new FadeTransition(Duration.millis(600), node);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.play();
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
        
        /**
         * Updates all dashboard components with current data
         */
        private void updateAllCharts() {
            updateSummaryDashboard();
        }
        
        // ========== Action Handlers ==========
        
        private void showCategoryManagement() {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Gestión de Categorías");
            dialog.setHeaderText("Administrar Categorías del Inventario");
            
            VBox content = new VBox(20);
            content.setPadding(new Insets(30));
            
            // Buttons for category actions
            Button addCatBtn = new Button("➕ Agregar Nueva Categoría");
            addCatBtn.setMaxWidth(Double.MAX_VALUE);
            addCatBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            addCatBtn.setOnAction(e -> {
                addCategory();
                dialog.close();
            });
            
            Button removeCatBtn = new Button("🗑️ Eliminar Categoría");
            removeCatBtn.setMaxWidth(Double.MAX_VALUE);
            removeCatBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 5px;");
            removeCatBtn.setOnAction(e -> {
                removeCategory();
                dialog.close();
            });
            
            Button listCatBtn = new Button("📋 Listar Todas las Categorías");
            listCatBtn.setMaxWidth(Double.MAX_VALUE);
            listCatBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            listCatBtn.setOnAction(e -> {
                listCategories();
                dialog.close();
            });
            
            content.getChildren().addAll(addCatBtn, removeCatBtn, listCatBtn);
            
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setMinWidth(700);
            dialog.getDialogPane().setMinHeight(400);
            dialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        }
        
        private void showProductManagement() {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Gestión de Productos");
            dialog.setHeaderText("Administrar Productos del Inventario");
            
            VBox content = new VBox(20);
            content.setPadding(new Insets(30));
            
            Button addProdBtn = new Button("➕ Agregar Nuevo Producto");
            addProdBtn.setMaxWidth(Double.MAX_VALUE);
            addProdBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            addProdBtn.setOnAction(e -> {
                addProduct();
                dialog.close();
            });
            
            Button updatePriceBtn = new Button("💰 Actualizar Precio de Producto");
            updatePriceBtn.setMaxWidth(Double.MAX_VALUE);
            updatePriceBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            updatePriceBtn.setOnAction(e -> {
                updatePrice();
                dialog.close();
            });
            
            Button removeProdBtn = new Button("🗑️ Eliminar Producto");
            removeProdBtn.setMaxWidth(Double.MAX_VALUE);
            removeProdBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 5px;");
            removeProdBtn.setOnAction(e -> {
                removeProduct();
                dialog.close();
            });
            
            Button listProdBtn = new Button("📋 Listar Todos los Productos");
            listProdBtn.setMaxWidth(Double.MAX_VALUE);
            listProdBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            listProdBtn.setOnAction(e -> {
                listProducts();
                dialog.close();
            });
            
            content.getChildren().addAll(addProdBtn, updatePriceBtn, removeProdBtn, listProdBtn);
            
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setMinWidth(750);
            dialog.getDialogPane().setMinHeight(480);
            dialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        }
        
        private void showStockManagement() {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Movimientos de Stock");
            dialog.setHeaderText("Registrar Entradas y Salidas");
            
            VBox content = new VBox(20);
            content.setPadding(new Insets(30));
            
            Button addStockBtn = new Button("➕ Agregar Stock (Entrada)");
            addStockBtn.setMaxWidth(Double.MAX_VALUE);
            addStockBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            addStockBtn.setOnAction(e -> {
                addStock();
                dialog.close();
            });
            
            Button removeStockBtn = new Button("➖ Quitar Stock (Salida)");
            removeStockBtn.setMaxWidth(Double.MAX_VALUE);
            removeStockBtn.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 15px; -fx-background-color: #2D5016; -fx-text-fill: white; -fx-background-radius: 5px;");
            removeStockBtn.setOnAction(e -> {
                removeStock();
                dialog.close();
            });
            
            content.getChildren().addAll(addStockBtn, removeStockBtn);
            
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setMinWidth(700);
            dialog.getDialogPane().setMinHeight(350);
            dialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        }
        
        private void showReports() {
            updateAllCharts();
            appendOutput("📊 Gráficos actualizados con los datos más recientes");
        }
        
        private void showSearch() {
            String idStr = getProductIdWithNameSearch(
                "Buscar Producto",
                "Búsqueda de Producto",
                "ID del producto:"
            );
            
            if (idStr != null && !idStr.trim().isEmpty()) {
                try {
                    String id = idStr.trim();
                    Product product = controller.findProductById(id).orElse(null);
                    if (product == null) {
                        showInfo("Búsqueda", "🔍 No se encontró ningún producto con ID: " + id);
                    } else {
                        Alert resultAlert = new Alert(Alert.AlertType.INFORMATION);
                        resultAlert.setTitle("Producto Encontrado");
                        resultAlert.setHeaderText("✓ Producto: " + product.getName());
                        
                        // Create custom content with large centered price
                        VBox content = new VBox(20);
                        content.setAlignment(Pos.CENTER);
                        content.setPadding(new Insets(30, 20, 30, 20));
                        
                        Label priceLabel = new Label("Precio de Venta");
                        priceLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: normal; -fx-text-fill: #555555;");
                        
                        Label priceValue = new Label("$" + String.format("%.2f", product.getSalePrice()));
                        priceValue.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                        priceValue.setAlignment(Pos.CENTER);
                        
                        content.getChildren().addAll(priceLabel, priceValue);
                        
                        resultAlert.getDialogPane().setContent(content);
                        resultAlert.getDialogPane().setMinWidth(700);
                        resultAlert.getDialogPane().setMinHeight(350);
                        resultAlert.getDialogPane().setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                        resultAlert.showAndWait();
                    }
                } catch (SQLException e) {
                    showError("Error", "Error en la búsqueda: " + e.getMessage());
                }
            }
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
        
        // ========== Category Operations ==========
        
        private void addCategory() {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Agregar Categoría");
            dialog.setHeaderText("Nueva Categoría");
            dialog.setContentText("Nombre de la categoría:");
            dialog.getDialogPane().setMinWidth(700);
            dialog.getDialogPane().setMinHeight(300);
            dialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
            dialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

            dialog.showAndWait().ifPresent(name -> {
                if (!name.trim().isEmpty()) {
                    try {
                        Category category = new Category(0, name.trim());
                        controller.executeCommand(CommandType.ADD_CATEGORY, category);
                        appendOutput("✓ Categoría creada: " + name);
                        updateAllCharts();
                    } catch (SQLException e) {
                        showError("Error", "No se pudo crear la categoría. " + e.getMessage());
                    }
                }
            });
        }

        private Optional<Category> chooseProductCategory(List<Category> categories) {
            ComboBox<Category> selector = new ComboBox<>();
            selector.getItems().addAll(categories);
            selector.setPromptText("Seleccioná una categoría");
            selector.setMaxWidth(Double.MAX_VALUE);

            Dialog<Category> dialog = new Dialog<>();
            dialog.setTitle("Seleccionar Categoría");
            dialog.setHeaderText("Categoría del Producto");
            DialogPane pane = dialog.getDialogPane();
            pane.setMinSize(750, 320);
            pane.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            StackPane content = new StackPane(selector);
            content.setPadding(new Insets(24));
            pane.setContent(content);
            pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            pane.lookupButton(ButtonType.OK).disableProperty().bind(selector.valueProperty().isNull());
            dialog.setResultConverter(button -> button == ButtonType.OK ? selector.getValue() : null);
            return dialog.showAndWait();
        }

        private void addProduct() {
            try {
                // Get available categories first
                List<Category> categories = controller.getAllCategories();
                if (categories.isEmpty()) {
                    showError("Error", "No hay categorías disponibles. Por favor crea una categoría primero.");
                    return;
                }

                // Dialog for product ID
                TextInputDialog idDialog = new TextInputDialog();
                idDialog.setTitle("Agregar Producto");
                idDialog.setHeaderText("Nuevo Producto");
                idDialog.setContentText("ID del producto (código de barras):");
                idDialog.getDialogPane().setMinWidth(750);
                idDialog.getDialogPane().setMinHeight(320);
                idDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                idDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                idDialog.showAndWait().ifPresent(productId -> {
                    if (!productId.trim().isEmpty()) {
                        // Dialog for product name
                        TextInputDialog nameDialog = new TextInputDialog();
                        nameDialog.setTitle("Agregar Producto");
                        nameDialog.setHeaderText("Nuevo Producto");
                        nameDialog.setContentText("Nombre del producto:");
                        nameDialog.getDialogPane().setMinWidth(750);
                        nameDialog.getDialogPane().setMinHeight(320);
                        nameDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                        nameDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                        nameDialog.showAndWait().ifPresent(name -> {
                            if (!name.trim().isEmpty()) {
                                // Dialog for cost price
                                TextInputDialog costDialog = new TextInputDialog("0.0");
                                costDialog.setTitle("Precio de Costo");
                                costDialog.setHeaderText("Precio de Costo");
                                costDialog.setContentText("Precio de costo:\n" + PriceInput.HINT);
                                costDialog.getDialogPane().setMinWidth(750);
                                costDialog.getDialogPane().setMinHeight(320);
                                costDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                                costDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                                costDialog.showAndWait().ifPresent(costStr -> {
                                    try {
                                        double costPrice = PriceInput.parse(costStr);

                                        // Dialog for sale price
                                        TextInputDialog saleDialog = new TextInputDialog(PriceInput.suggestedSalePrice(costPrice));
                                        saleDialog.setTitle("Precio de Venta");
                                        saleDialog.setHeaderText("Precio de Venta");
                                        saleDialog.setContentText("Precio de venta:\n" + PriceInput.HINT);
                                        saleDialog.getDialogPane().setMinWidth(750);
                                        saleDialog.getDialogPane().setMinHeight(320);
                                        saleDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                                        saleDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                                        saleDialog.showAndWait().ifPresent(saleStr -> {
                                            try {
                                                double salePrice = PriceInput.parse(saleStr);

                                                // Dialog for initial stock
                                                TextInputDialog stockDialog = new TextInputDialog("0");
                                                stockDialog.setTitle("Stock Inicial");
                                                stockDialog.setHeaderText("Stock Inicial");
                                                stockDialog.setContentText("Cantidad inicial en stock:");
                                                stockDialog.getDialogPane().setMinWidth(750);
                                                stockDialog.getDialogPane().setMinHeight(320);
                                                stockDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                                                stockDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                                                stockDialog.showAndWait().ifPresent(stockStr -> {
                                                    try {
                                                        int stock = Integer.parseInt(stockStr.trim());

                                                        chooseProductCategory(categories).ifPresent(category -> {
                                                            try {
                                                                Product product = ProductFactory.createProduct(name.trim(), costPrice, salePrice, stock, category);
                                                                product.setId(productId.trim()); // Set the barcode ID
                                                                controller.executeCommand(CommandType.ADD_PRODUCT, product);
                                                                appendOutput("✓ Producto creado: " + name.trim() +
                                                                    " (ID: " + productId.trim() + ", Categoría: " + category.getName() + ")");
                                                                updateAllCharts();
                                                            } catch (SQLException e) {
                                                                String errorMsg = e.getMessage().contains("already exists")
                                                                    ? "Ya existe un producto con el nombre '" + name.trim() + "' o el ID '" + productId.trim() + "'"
                                                                    : "No se pudo crear el producto: " + e.getMessage();
                                                                showError("Error", errorMsg);
                                                            }
                                                        });

                                                    } catch (NumberFormatException e) {
                                                        showError("Error", "Stock debe ser un número entero válido.");
                                                    }
                                                });

                                            } catch (NumberFormatException e) {
                                                showError("Error", "Ingresá un precio de venta válido, mayor o igual a cero. " + PriceInput.HINT);
                                            }
                                        });

                                    } catch (NumberFormatException e) {
                                        showError("Error", "Ingresá un precio de costo válido, mayor o igual a cero. " + PriceInput.HINT);
                                    }
                                });
                            }
                        });

                    } else {
                        showError("Error", "ID no puede estar vacío.");
                    }
                });

            } catch (SQLException e) {
                showError("Error", "Error al obtener categorías: " + e.getMessage());
            }
        }

        private void listProducts() {
            try {
                List<Product> products = controller.getAllProducts();
                if (products.isEmpty()) {
                    showInfo("Productos", "No hay productos registrados.");
                    return;
                }
                
                // Create table dialog
                Dialog<ButtonType> dialog = new Dialog<>();
                dialog.setTitle("Lista de Productos");
                dialog.setHeaderText("Todos los Productos del Inventario");
                
                // Create TableView
                TableView<Product> table = new TableView<>();
                table.setItems(javafx.collections.FXCollections.observableArrayList(products));
                table.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                table.setFixedCellSize(35);
                
                // Define columns
                TableColumn<Product, String> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getId()));
                idCol.setPrefWidth(120);
                idCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
                nameCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));
                nameCol.setPrefWidth(250);
                nameCol.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Product, Integer> stockCol = new TableColumn<>("Stock");
                stockCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getStockQuantity()).asObject());
                stockCol.setPrefWidth(90);
                stockCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Product, String> costCol = new TableColumn<>("Precio Costo");
                costCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        String.format("$%.2f", cellData.getValue().getCostPrice())));
                costCol.setPrefWidth(120);
                costCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Product, String> saleCol = new TableColumn<>("Precio Venta");
                saleCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        String.format("$%.2f", cellData.getValue().getSalePrice())));
                saleCol.setPrefWidth(120);
                saleCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Product, String> categoryCol = new TableColumn<>("Categoría");
                categoryCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getCategory() != null ? 
                            cellData.getValue().getCategory().getName() : "Sin categoría"));
                categoryCol.setPrefWidth(180);
                categoryCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                table.getColumns().addAll(idCol, nameCol, stockCol, costCol, saleCol, categoryCol);
                
                // Set table properties
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
                table.setPrefHeight(500);
                table.setPrefWidth(950);
                
                VBox content = new VBox(15);
                content.setPadding(new Insets(15));
                
                Label summary = new Label("Total de productos: " + products.size());
                summary.setStyle("-fx-font-weight: bold; -fx-font-size: 17px;");
                
                content.getChildren().addAll(summary, table);
                
                dialog.getDialogPane().setContent(content);
                dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
                dialog.showAndWait();
                
            } catch (SQLException e) {
                showError("Error", "No se pudieron listar los productos: " + e.getMessage());
            }
        }

        private void listCategories() {
            try {
                List<Category> categories = controller.getAllCategories();
                if (categories.isEmpty()) {
                    showInfo("Categorías", "No hay categorías registradas.");
                    return;
                }
                
                // Create table dialog
                Dialog<ButtonType> dialog = new Dialog<>();
                dialog.setTitle("Lista de Categorías");
                dialog.setHeaderText("Todas las Categorías del Inventario");
                
                // Create TableView
                TableView<Category> table = new TableView<>();
                table.setItems(javafx.collections.FXCollections.observableArrayList(categories));
                table.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                table.setFixedCellSize(35);
                
                // Define columns
                TableColumn<Category, Integer> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getId()).asObject());
                idCol.setPrefWidth(100);
                idCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Category, String> nameCol = new TableColumn<>("Nombre");
                nameCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));
                nameCol.setPrefWidth(450);
                nameCol.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                
                table.getColumns().addAll(idCol, nameCol);
                
                // Set table properties
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
                table.setPrefHeight(500);
                table.setPrefWidth(600);
                
                VBox content = new VBox(15);
                content.setPadding(new Insets(15));
                
                Label summary = new Label("Total de categorías: " + categories.size());
                summary.setStyle("-fx-font-weight: bold; -fx-font-size: 17px;");
                
                content.getChildren().addAll(summary, table);
                
                dialog.getDialogPane().setContent(content);
                dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
                dialog.showAndWait();
                
            } catch (SQLException e) {
                showError("Error", "No se pudieron listar las categorías: " + e.getMessage());
            }
        }

        private void updatePrice() {
            String productId = getProductIdWithNameSearch(
                "Actualizar Precio",
                "Actualizar Precio de Producto",
                "ID del producto (código de barras):"
            );
            
            if (productId != null && !productId.trim().isEmpty()) {
                // Dialog for new cost price
                TextInputDialog costDialog = new TextInputDialog();
                costDialog.setTitle("Precio de Costo");
                costDialog.setHeaderText("Nuevo Precio de Costo");
                costDialog.setContentText("Nuevo precio de costo:\n" + PriceInput.HINT);
                costDialog.getDialogPane().setMinWidth(750);
                costDialog.getDialogPane().setMinHeight(320);
                costDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                costDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                costDialog.showAndWait().ifPresent(costStr -> {
                    try {
                        double newCostPrice = PriceInput.parse(costStr);

                        // Dialog for new sale price
                        TextInputDialog saleDialog = new TextInputDialog();
                        saleDialog.setTitle("Precio de Venta");
                        saleDialog.setHeaderText("Nuevo Precio de Venta");
                        saleDialog.setContentText("Nuevo precio de venta:\n" + PriceInput.HINT);
                        saleDialog.getDialogPane().setMinWidth(750);
                        saleDialog.getDialogPane().setMinHeight(320);
                        saleDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                        saleDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                        saleDialog.showAndWait().ifPresent(saleStr -> {
                            try {
                                double newSalePrice = PriceInput.parse(saleStr);

                                // Create product object with ID
                                Product product = new Product();
                                product.setId(productId.trim());

                                // Execute update price command
                                controller.updatePrice(product, newCostPrice, newSalePrice);
                                
                                appendOutput(String.format("✓ Precios actualizados para producto ID %s: Costo=$%.2f, Venta=$%.2f",
                                    productId.trim(), newCostPrice, newSalePrice));
                                updateAllCharts();
                            } catch (NumberFormatException e) {
                                showError("Error", "Ingresá un precio de venta válido, mayor o igual a cero. " + PriceInput.HINT);
                            } catch (SQLException e) {
                                showError("Error", "No se pudo actualizar el precio: " + e.getMessage());
                            }
                        });

                    } catch (NumberFormatException e) {
                        showError("Error", "Ingresá un precio de costo válido, mayor o igual a cero. " + PriceInput.HINT);
                    }
                });
            }
        }

        private void addStock() {
            String productId = getProductIdWithNameSearch(
                "Agregar Stock",
                "Agregar Stock a Producto",
                "ID del producto (código de barras):"
            );
            
            if (productId != null && !productId.trim().isEmpty()) {
                TextInputDialog quantityDialog = new TextInputDialog("1");
                quantityDialog.setTitle("Agregar Stock");
                quantityDialog.setHeaderText("Cantidad a agregar");
                quantityDialog.setContentText("Cantidad:");
                quantityDialog.getDialogPane().setMinWidth(750);
                quantityDialog.getDialogPane().setMinHeight(320);
                quantityDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                quantityDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                quantityDialog.showAndWait().ifPresent(quantityStr -> {
                    try {
                        int quantity = Integer.parseInt(quantityStr.trim());
                        Product product = new Product();
                        product.setId(productId.trim());

                        Movement movement = new Movement();
                        movement.setProduct(product);
                        movement.setQuantity(quantity);
                        movement.setType(Movement.MovementType.STOCK_ENTRY);
                        movement.setDescription("Entrada de stock desde interfaz");
                        movement.setDateTime(null); // Will use current time

                        controller.executeCommand(CommandType.ADD_STOCK, movement);
                        appendOutput("✓ Stock agregado: " + quantity + " unidades al producto ID " + productId);
                        updateAllCharts();
                    } catch (NumberFormatException ex) {
                        showError("Error", "Cantidad inválida");
                    } catch (SQLException ex) {
                        showError("Error", "No se pudo agregar stock: " + ex.getMessage());
                    }
                });
            }
        }

        private void removeStock() {
            String productId = getProductIdWithNameSearch(
                "Quitar Stock",
                "Quitar Stock de Producto",
                "ID del producto (código de barras):"
            );
            
            if (productId != null && !productId.trim().isEmpty()) {
                TextInputDialog quantityDialog = new TextInputDialog("1");
                quantityDialog.setTitle("Quitar Stock");
                quantityDialog.setHeaderText("Cantidad a quitar");
                quantityDialog.setContentText("Cantidad:");
                quantityDialog.getDialogPane().setMinWidth(750);
                quantityDialog.getDialogPane().setMinHeight(320);
                quantityDialog.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");
                quantityDialog.getEditor().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-pref-height: 50px;");

                quantityDialog.showAndWait().ifPresent(quantityStr -> {
                    try {
                        int quantity = Integer.parseInt(quantityStr.trim());
                        Product product = new Product();
                        product.setId(productId.trim());

                        Movement movement = new Movement();
                        movement.setProduct(product);
                        movement.setQuantity(quantity);
                        movement.setType(Movement.MovementType.STOCK_EXIT);
                        movement.setDescription("Salida de stock desde interfaz");
                        movement.setDateTime(null); // Will use current time

                        controller.executeCommand(CommandType.REMOVE_STOCK, movement);
                        appendOutput("✓ Stock quitado: " + quantity + " unidades del producto ID " + productId);
                        updateAllCharts();
                    } catch (NumberFormatException ex) {
                        showError("Error", "Cantidad inválida");
                    } catch (SQLException ex) {
                        showError("Error", "No se pudo quitar stock: " + ex.getMessage());
                    }
                });
            }
        }

        private void removeProduct() {
            String productId = getProductIdWithNameSearch(
                "Eliminar Producto",
                "Eliminar Producto del Inventario",
                "ID del producto (código de barras):"
            );
            
            if (productId != null && !productId.trim().isEmpty()) {
                // Confirmation dialog
                Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                confirmAlert.setTitle("Confirmar Eliminación");
                confirmAlert.setHeaderText("¿Está seguro que desea eliminar este producto?");
                confirmAlert.setContentText("ID: " + productId.trim() + "\n\nEsta acción no se puede deshacer.");
                confirmAlert.getDialogPane().setMinWidth(700);
                confirmAlert.getDialogPane().setMinHeight(300);
                confirmAlert.getDialogPane().setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #000000;");

                confirmAlert.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        try {
                            controller.executeCommand(CommandType.REMOVE_PRODUCT, productId.trim());
                            appendOutput("✓ Producto eliminado: " + productId.trim());
                            updateAllCharts();
                        } catch (SQLException e) {
                            showError("Error", "No se pudo eliminar el producto: " + e.getMessage());
                        }
                    }
                });
            }
        }

        private void removeCategory() {
            try {
                // Get all categories
                List<Category> allCategories = controller.getAllCategories();
                if (allCategories.isEmpty()) {
                    showInfo("Sin Categorías", "No hay categorías registradas en el sistema.");
                    return;
                }
                
                // Create selection dialog
                Dialog<Category> dialog = new Dialog<>();
                dialog.setTitle("Eliminar Categoría");
                dialog.setHeaderText("Selecciona la categoría a eliminar");
                
                VBox content = new VBox(10);
                content.setPadding(new Insets(20));
                
                // TableView for categories
                TableView<Category> table = new TableView<>();
                table.setPrefHeight(400);
                table.setPrefWidth(650);
                table.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                table.setFixedCellSize(35);
                
                // Define columns
                TableColumn<Category, Integer> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getId()).asObject());
                idCol.setPrefWidth(100);
                idCol.setStyle("-fx-alignment: CENTER; -fx-font-size: 15px; -fx-font-weight: bold;");
                
                TableColumn<Category, String> nameCol = new TableColumn<>("Nombre");
                nameCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));
                nameCol.setPrefWidth(550);
                nameCol.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                
                table.getColumns().addAll(idCol, nameCol);
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
                
                // Set items
                javafx.collections.ObservableList<Category> categories = 
                    javafx.collections.FXCollections.observableArrayList(allCategories);
                table.setItems(categories);
                
                Label infoLabel = new Label("Si la categoría tiene productos, elegí adónde trasladarlos.");
                infoLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #d32f2f; -fx-font-weight: bold;");
                
                Label countLabel = new Label("Total: " + allCategories.size() + " categorías");
                countLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #333;");
                countLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #666;");
                
                content.getChildren().addAll(
                    new Label("Selecciona una categoría:"),
                    table,
                    infoLabel,
                    countLabel
                );
                
                dialog.getDialogPane().setContent(content);
                
                // Add buttons
                ButtonType deleteButtonType = new ButtonType("Eliminar", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
                dialog.getDialogPane().getButtonTypes().addAll(deleteButtonType, ButtonType.CANCEL);
                
                // Enable/disable delete button based on selection
                javafx.scene.Node deleteButton = dialog.getDialogPane().lookupButton(deleteButtonType);
                deleteButton.setDisable(true);
                
                table.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
                    deleteButton.setDisable(newSelection == null);
                });
                
                // Result converter
                dialog.setResultConverter(dialogButton -> {
                    if (dialogButton == deleteButtonType) {
                        return table.getSelectionModel().getSelectedItem();
                    }
                    return null;
                });
                
                // Show and get result
                java.util.Optional<Category> result = dialog.showAndWait();
                if (result.isPresent()) {
                    Category selectedCategory = result.get();
                    
                    confirmCategoryRemoval(selectedCategory, allCategories);
                }
                
            } catch (SQLException e) {
                showError("Error", "Error al obtener categorías: " + e.getMessage());
            }
        }

        private void confirmCategoryRemoval(Category category, List<Category> categories) throws SQLException {
            int count = controller.countProductsInCategory(category.getId());
            List<Category> destinations = categories.stream()
                .filter(candidate -> candidate.getId() != category.getId())
                .toList();
            if (count > 0 && destinations.isEmpty()) {
                showInfo("No se puede eliminar la categoría",
                    "Creá otra categoría para trasladar los productos de «" + category.getName() + "».");
                return;
            }

            ButtonType remove = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "", remove, ButtonType.CANCEL);
            confirmation.setTitle("Confirmar eliminación");
            confirmation.setHeaderText("¿Eliminar la categoría «" + category.getName() + "»?");
            DialogPane pane = confirmation.getDialogPane();
            pane.setMinSize(700, 300);
            pane.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            ComboBox<Category> destination = new ComboBox<>();
            if (count > 0) {
                destination.getItems().addAll(destinations);
                destination.setPromptText("Seleccioná una categoría");
                destination.setMaxWidth(Double.MAX_VALUE);
                destinations.stream().filter(candidate -> candidate.getName().strip().equalsIgnoreCase("Otros"))
                    .findFirst().ifPresent(destination::setValue);
                String message = count == 1 ? "Se trasladará 1 producto." : "Se trasladarán " + count + " productos.";
                Label label = new Label("Categoría de destino");
                label.setLabelFor(destination);
                pane.setContent(new VBox(12, new Label(message), label, destination));
                pane.lookupButton(remove).disableProperty().bind(destination.valueProperty().isNull());
            } else {
                confirmation.setContentText("Tiene 0 productos.\nEsta acción no se puede deshacer.");
            }

            if (confirmation.showAndWait().filter(remove::equals).isPresent()) {
                Category selected = destination.getValue();
                Integer destinationId = selected == null ? null : selected.getId();
                try {
                    controller.removeCategory(category.getId(), destinationId);
                    appendOutput("✓ Categoría eliminada: " + category.getName());
                    updateAllCharts();
                } catch (SQLException e) {
                    showError("Error", "No se pudo eliminar la categoría: " + e.getMessage());
                }
            }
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
                table.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
                table.setFixedCellSize(35);
                
                // Define columns
                TableColumn<Product, String> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getId()));
                idCol.setPrefWidth(150);
                idCol.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-alignment: CENTER;");
                
                TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
                nameCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));
                nameCol.setPrefWidth(320);
                nameCol.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
                
                TableColumn<Product, Integer> stockCol = new TableColumn<>("Stock");
                stockCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getStockQuantity()).asObject());
                stockCol.setPrefWidth(100);
                stockCol.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-alignment: CENTER;");
                
                TableColumn<Product, String> priceCol = new TableColumn<>("Precio Venta");
                priceCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        String.format("$%.2f", cellData.getValue().getSalePrice())));
                priceCol.setPrefWidth(150);
                priceCol.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-alignment: CENTER;");
                
                TableColumn<Product, String> categoryCol = new TableColumn<>("Categoría");
                categoryCol.setCellValueFactory(cellData -> 
                    new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getCategory() != null ? 
                            cellData.getValue().getCategory().getName() : "Sin categoría"));
                categoryCol.setPrefWidth(200);
                categoryCol.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-alignment: CENTER;");
                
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
