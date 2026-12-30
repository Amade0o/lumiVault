package view.desktop;

import controller.Controller;
import database.DatabaseConnection;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ContextMenuEvent;
import javafx.stage.Stage;
import model.Category;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

// Arranque y navegación de la ventana principal.
public class MainApp extends Application {

    private Controller controller;
    private BorderPane mainLayout;
    private AdministrationView administrationView;
    private ScrollPane administrationScroll;
    private ScrollPane counterScroll;
    private CounterView counterView;
    private Button navigation;

    @Override
    public void start(Stage primaryStage) {
        mainLayout = new BorderPane();
        Image logo = new Image(getClass().getResource("/images/lumi-logo.png").toExternalForm());
        Scene scene = new Scene(mainLayout, 1100, 750);

        String css = getClass().getResource("/styles/app.css").toExternalForm();
        scene.getStylesheets().addAll(css, getClass().getResource("/styles/counter.css").toExternalForm(),
            getClass().getResource("/styles/products.css").toExternalForm(),
            getClass().getResource("/styles/catalog-table.css").toExternalForm());

        primaryStage.setTitle("LumiVault");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(400);
        primaryStage.setMinHeight(420);

        primaryStage.getIcons().add(logo);

        scene.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, event -> event.consume());
        openCatalog(primaryStage, logo);
        primaryStage.show();
    }

    private void openCatalog(Stage stage, Image logo) {
        try {
            DatabaseConnection.getInstance().getConnection();
        } catch (SQLException failure) {
            showCatalogError(stage, logo, failure);
            return;
        }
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
    }

    private void showCatalogError(Stage stage, Image logo, SQLException failure) {
        Path catalog = null;
        try {
            catalog = DatabaseConnection.getInstance().getCatalogPath();
        } catch (IOException ignored) {
            // El error de apertura ya explica por qué no se encontró la ruta.
        }
        Path folder = catalog == null ? null : catalog.getParent();
        boolean folderReady = folder != null && Files.isDirectory(folder);
        boolean missing = folderReady && Files.notExists(catalog);

        Label heading = ProductsView.label(
            missing ? "Copiá tu catálogo para continuar" : "No se pudo abrir el catálogo", "products-heading");
        String message = missing
            ? "Con v1 cerrada, copiá el archivo lumivault.db respaldado a:\n" + folder
                + "\nDespués pulsá «Volver a intentar»."
            : failure.getMessage();
        Label detail = ProductsView.label(message, "products-detail");

        Button openFolder = ProductsView.button("Abrir carpeta");
        openFolder.getStyleClass().add("products-secondary");
        openFolder.setDisable(!folderReady);
        openFolder.setOnAction(event -> openCatalogFolder(folder, detail));
        Button retry = ProductsView.button("Volver a intentar");
        retry.setOnAction(event -> openCatalog(stage, logo));
        Button close = ProductsView.button("Cerrar LumiVault");
        close.getStyleClass().add("products-secondary");
        close.setOnAction(event -> stage.close());

        VBox error = new VBox(12, heading, detail, new FlowPane(8, 8, openFolder, retry, close));
        error.setPadding(new Insets(24));
        mainLayout.setCenter(scrollPage(error));
    }

    private void openCatalogFolder(Path folder, Label detail) {
        try {
            Desktop.getDesktop().open(folder.toFile());
        } catch (IOException | UnsupportedOperationException | IllegalArgumentException failure) {
            detail.setText("No se pudo abrir la carpeta automáticamente. Abrí esta ruta:\n" + folder
                + "\nDespués pulsá «Volver a intentar».");
        }
    }

    @Override
    public void stop() {
        DatabaseConnection.getInstance().closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }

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

    private ScrollPane scrollPage(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private void showAdministration() {
        if (administrationView == null) {
            var catalogPath = DatabaseConnection.getInstance().getActiveDatabase();
            administrationView = new AdministrationView(catalogPath, this::showProducts,
                this::showCategories, this::showStock);
            administrationScroll = scrollPage(administrationView);
        }
        mainLayout.setCenter(administrationScroll);
        navigation.setText("Volver al mostrador");
    }

    private void showCounter() {
        mainLayout.setCenter(counterScroll);
        navigation.setText("Administrar");
        counterScroll.setVvalue(0);
        counterView.activate();
    }

    private void showCategories() {
        showCategories(null);
    }

    private void showCategories(Integer selectedId) {
        CategoriesView categories = new CategoriesView(controller, this::showAdministration,
            this::showCategoryProducts, administrationView::appendActivity);
        mainLayout.setCenter(categories);
        categories.open(selectedId);
    }

    private void showCategoryProducts(Category category) {
        ProductsView products = new ProductsView(controller, () -> showCategories(category.getId()),
            administrationView::appendActivity);
        products.limitToCategory(category);
        mainLayout.setCenter(products);
        products.open();
    }

    private void showProducts() {
        ProductsView products = new ProductsView(controller, this::showAdministration,
            administrationView::appendActivity);
        mainLayout.setCenter(products);
        products.open();
    }

    private void showStock() {
        StockView stock = new StockView(controller, this::showAdministration,
            administrationView::appendActivity);
        mainLayout.setCenter(stock);
        stock.open();
    }

}
