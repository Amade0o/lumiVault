    package view.desktop;

    import controller.Controller;
    import database.DatabaseConnection;
    import javafx.application.Application;
    import javafx.application.Platform;
    import javafx.css.PseudoClass;
    import javafx.geometry.Insets;
    import javafx.geometry.Pos;
    import javafx.scene.input.ContextMenuEvent;
    import javafx.scene.Group;
    import javafx.scene.Node;
    import javafx.scene.Scene;
    import javafx.scene.shape.SVGPath;
    import javafx.scene.transform.Scale;
    import javafx.scene.control.*;
    import javafx.scene.layout.*;
    import javafx.scene.image.Image;
    import javafx.scene.image.ImageView;
    import javafx.stage.Stage;
    import model.Category;

    import java.sql.SQLException;

    /**
     * JavaFX application for LumiVault inventory system.
     * Modern Material Design UI with professional aesthetics.
     */
    public class MainApp extends Application {

        private Controller controller;
        private TextArea outputArea;
        private BorderPane mainLayout;
        private ScrollPane dashboardView;
        private ScrollPane counterScroll;
        private CounterView counterView;
        private Button navigation;

        @Override
        public void start(Stage primaryStage) {
            mainLayout = new BorderPane();
            Image logo = new Image(getClass().getResource("/images/lumi-logo.png").toExternalForm());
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

            primaryStage.getIcons().add(logo);

            scene.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, event -> event.consume());
            try {
                DatabaseConnection.getInstance().getConnection();
                controller = new Controller();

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

                mainLayout.setTop(createHeader(logo));
                showCounter();

                Platform.runLater(counterView::activate);
            } catch (SQLException failure) {
                Label heading = ProductsView.label("No se pudo abrir el catálogo", "products-heading");
                Label detail = ProductsView.label(failure.getMessage(), "products-detail");
                Button close = ProductsView.button("Cerrar LumiVault");
                close.setOnAction(event -> primaryStage.close());
                VBox error = new VBox(12, heading, detail, close);
                error.setPadding(new Insets(24));
                mainLayout.setCenter(scrollPage(error));
            }
            primaryStage.show();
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

        private VBox createHeader(Image applicationLogo) {
            Label brand = new Label("LumiVault");
            brand.getStyleClass().add("app-brand");
            brand.setMinWidth(Region.USE_PREF_SIZE);
            ImageView logo = new ImageView(applicationLogo);
            logo.setFitWidth(32);
            logo.setFitHeight(32);
            logo.setPreserveRatio(true);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            navigation = new Button();
            navigation.setId("app-navigation");
            navigation.getStyleClass().add("app-navigation");
            navigation.setMinWidth(Region.USE_PREF_SIZE);
            navigation.setOnAction(event -> {
                if (mainLayout.getCenter() == counterScroll) {
                    showAdministration();
                } else {
                    showCounter();
                }
            });

            HBox bar = new HBox(8, logo, brand, spacer, navigation);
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
            dashboard.getChildren().addAll(heading, cards, createStockSection(), activitySection, catalogLocation);
            return dashboard;
        }

        private HBox createStockSection() {
            Label title = ProductsView.label("Stock", "product-field-label");
            title.setGraphic(administrationIcon("M 3 7 H 21 V 21 H 3 Z M 2 3 H 22 V 7 H 2 Z M 9 12 H 15", 0.8));
            title.setGraphicTextGap(8);
            Button stock = ProductsView.button("Registrar movimientos");
            stock.setId("admin-stock");
            stock.setAccessibleText("Registrar movimientos de stock");
            stock.getStyleClass().add("products-add");
            stock.setOnAction(event -> showStockManagement());

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox section = new HBox(12, title, spacer, stock);
            section.setAlignment(Pos.CENTER_LEFT);
            section.getStyleClass().add("products-list");
            return section;
        }

        private TilePane createAdministrationCards() {
            TilePane cards = cardTiles(310);
            cards.getChildren().addAll(
                createLargeActionCard(administrationIcon(
                    "M 3 7 L 12 2 L 21 7 V 17 L 12 22 L 3 17 Z M 3 7 L 12 12 L 21 7 M 12 12 V 22", 1.6),
                    "Gestión de Productos",
                    "Altas, bajas y precios de venta", this::showProductManagement),
                createLargeActionCard(administrationIcon(
                    "M 3 5 H 9 L 12 8 H 21 V 20 H 3 Z M 3 11 H 21", 1.6),
                    "Gestión de Categorías",
                    "Organizá el catálogo por categorías", this::showCategoryManagement)
            );
            return cards;
        }

        private Node administrationIcon(String outline, double size) {
            SVGPath icon = new SVGPath();
            icon.setContent(outline);
            icon.getStyleClass().add("admin-icon");
            icon.getTransforms().add(new Scale(size, size));
            return new Group(icon);
        }

        private TilePane cardTiles(double width) {
            TilePane cards = new TilePane(16, 16);
            cards.setPrefTileWidth(width);
            cards.setAlignment(Pos.CENTER);
            return cards;
        }

        private VBox createLargeActionCard(Node icon, String title, String description, Runnable action) {
            Label titleLabel = ProductsView.label(title, "admin-card-title");
            Label detail = ProductsView.label(description, "admin-card-detail");
            detail.setMinHeight(Region.USE_PREF_SIZE);
            Button open = ProductsView.button("Abrir");
            open.setAccessibleText("Abrir " + title);
            open.setMaxWidth(Double.MAX_VALUE);
            open.setOnAction(event -> action.run());

            Region spacer = new Region();
            VBox.setVgrow(spacer, Priority.ALWAYS);
            StackPane iconArea = new StackPane(icon);
            iconArea.setMinHeight(36);
            iconArea.setAlignment(Pos.CENTER_LEFT);
            VBox card = new VBox(12, iconArea, titleLabel, detail, spacer, open);
            card.getStyleClass().add("admin-card");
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
            StockView stock = new StockView(controller, this::showAdministration,
                activity -> appendOutput("✓ " + activity));
            mainLayout.setCenter(stock);
            stock.open();
        }

        private void appendOutput(String text) {
            outputArea.appendText(text + "\n");
        }

    }
